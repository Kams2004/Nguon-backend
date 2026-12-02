package com.example.ngoun.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Which addresses may vote, and the one form each address is counted under.
 *
 * Throwaway-mail services hand out unlimited inboxes, so only the mainstream
 * providers are accepted. Gmail ignores dots and anything after "+", and the
 * other providers ignore "+tag", so those variants all collapse to one address
 * — otherwise one inbox could vote again and again.
 *
 * Extra domains (a school or company address an organiser vouches for) go in
 * app.vote.extra-allowed-domains, comma separated.
 */
@Component
public class VoteEmailPolicy {

    static final List<String> PROVIDERS = List.of(
            "gmail.com", "googlemail.com",
            "yahoo.com", "yahoo.fr", "yahoo.co.uk", "yahoo.ca", "ymail.com", "rocketmail.com", "myyahoo.com",
            "outlook.com", "outlook.fr", "hotmail.com", "hotmail.fr", "hotmail.co.uk", "live.com", "live.fr", "msn.com",
            "icloud.com", "me.com", "mac.com",
            "aol.com", "aol.fr",
            "proton.me", "protonmail.com",
            "gmx.com", "gmx.fr", "gmx.de",
            "orange.fr", "wanadoo.fr", "free.fr", "sfr.fr", "laposte.net",
            "zoho.com", "zohomail.com", "yandex.com"
    );

    private static final Set<String> PROVIDER_SET = Set.copyOf(PROVIDERS);

    /** A mainstream mail provider (ignores app.vote.extra-allowed-domains). */
    public static boolean isProvider(String domain) {
        return PROVIDER_SET.contains(domain);
    }

    /** Providers people mean when they mistype; checked in this order for a suggestion. */
    private static final List<String> SUGGESTIONS = List.of(
            "gmail.com", "icloud.com", "yahoo.fr", "yahoo.com", "outlook.com", "outlook.fr", "hotmail.com", "hotmail.fr");

    private final Set<String> allowed;

    public VoteEmailPolicy(@Value("${app.vote.extra-allowed-domains:}") String extra) {
        this.allowed = Stream.concat(PROVIDERS.stream(), Arrays.stream(extra.split(",")))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** The address a vote is stored and counted under. Expects a trimmed, lower-case address. */
    public static String canonical(String email) {
        int at = email.lastIndexOf('@');
        if (at <= 0) return email;
        String local = email.substring(0, at);
        String domain = email.substring(at + 1);
        int plus = local.indexOf('+');
        if (plus > 0) local = local.substring(0, plus);
        if (domain.equals("gmail.com") || domain.equals("googlemail.com")) {
            local = local.replace(".", "");
            domain = "gmail.com";
        }
        return local + "@" + domain;
    }

    /** Null when the address may vote, otherwise the message to show the voter. */
    public String refusal(String email) {
        String domain = email.substring(email.lastIndexOf('@') + 1);
        if (allowed.contains(domain)) return null;
        String local = email.substring(0, email.lastIndexOf('@'));
        String guess = suggest(domain);
        if (guess != null) {
            return "Adresse email mal saisie. Vouliez-vous dire " + local + "@" + guess + " ?";
        }
        return "Cette adresse email n'est pas acceptée pour le vote. "
                + "Utilisez une adresse Gmail, Yahoo, Outlook/Hotmail ou iCloud.";
    }

    static String suggest(String domain) {
        for (String p : SUGGESTIONS) {
            if (domain.endsWith(p)) return p; // "68gmail.com", "x.icloud.com"
        }
        String best = null;
        int bestDistance = 3;
        for (String p : SUGGESTIONS) {
            int d = distance(domain, p);
            // Two edits only with the same first letter: "gmial" is gmail, "yopmail" is not hotmail.
            if (d == 2 && domain.charAt(0) != p.charAt(0)) continue;
            if (d < bestDistance) {
                best = p;
                bestDistance = d;
            }
        }
        if (best != null) return best;
        // "gmail.comm", "icloud.col", "gmail.cm": right provider name, broken ending.
        String name = domain.contains(".") ? domain.substring(0, domain.indexOf('.')) : domain;
        for (String p : SUGGESTIONS) {
            if (p.startsWith(name + ".")) return p;
        }
        return null;
    }

    private static int distance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }
}
