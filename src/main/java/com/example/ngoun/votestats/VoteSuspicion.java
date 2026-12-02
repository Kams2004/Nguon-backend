package com.example.ngoun.votestats;

import com.example.ngoun.service.VoteEmailPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Flags confirmed votes that look like ballot stuffing, for the admin. Nothing
 * is deleted or excluded from the official count: organisers decide.
 *
 *  - THROWAWAY: the domain is not a mainstream provider and 5+ confirmed votes
 *    used it (temporary-mail services such as sucote.com, rlburg.com).
 *  - DUPLICATE: same inbox as an earlier vote in the same category (Gmail dots,
 *    "+1", "+2"... variants). The earliest vote of the inbox stays clean.
 *  - OTHER_DOMAIN: a non-mainstream domain used fewer than 5 times — usually a
 *    school or company address, to check by hand; not counted as suspect.
 *
 * Same rules as the organisers' spreadsheet (Nguon-2026-votes-signales.xlsx).
 */
@Component
@RequiredArgsConstructor
public class VoteSuspicion {

    public enum Flag {
        THROWAWAY("Email jetable", true),
        DUPLICATE("Doublon (même boîte email)", true),
        OTHER_DOMAIN("Autre domaine (à vérifier)", false);

        public final String label;
        /** Counted as suspect in the "valid votes" figure. */
        public final boolean suspect;

        Flag(String label, boolean suspect) {
            this.label = label;
            this.suspect = suspect;
        }
    }

    static final int THROWAWAY_MIN_VOTES = 5;
    private static final long TTL_MS = 60_000;

    private final JdbcTemplate jdbc;

    private volatile Map<Long, Flag> cache = Map.of();
    private volatile long cachedAt = 0;

    record Row(long id, String email, String category) {}

    /** Vote id -> flag, for flagged confirmed votes only. Recomputed at most once a minute. */
    public Map<Long, Flag> flags() {
        if (System.currentTimeMillis() - cachedAt < TTL_MS) return cache;
        synchronized (this) {
            if (System.currentTimeMillis() - cachedAt < TTL_MS) return cache;
            List<Row> rows = jdbc.query(
                    "select id, lower(trim(email)) as email, category from votes where verified order by verified_at, id",
                    (rs, i) -> new Row(rs.getLong("id"), rs.getString("email"), rs.getString("category")));
            cache = compute(rows);
            cachedAt = System.currentTimeMillis();
            return cache;
        }
    }

    static Map<Long, Flag> compute(List<Row> rows) {
        Map<String, Integer> perDomain = new HashMap<>();
        for (Row r : rows) perDomain.merge(domainOf(r.email()), 1, Integer::sum);

        Map<Long, Flag> out = new HashMap<>();
        Set<String> seenInbox = new HashSet<>();
        for (Row r : rows) {
            String domain = domainOf(r.email());
            if (!VoteEmailPolicy.isProvider(domain)) {
                out.put(r.id(), perDomain.get(domain) >= THROWAWAY_MIN_VOTES ? Flag.THROWAWAY : Flag.OTHER_DOMAIN);
            } else if (!seenInbox.add(r.category() + "|" + VoteEmailPolicy.canonical(r.email()))) {
                out.put(r.id(), Flag.DUPLICATE);
            }
        }
        return out;
    }

    private static String domainOf(String email) {
        return email.substring(email.lastIndexOf('@') + 1);
    }
}
