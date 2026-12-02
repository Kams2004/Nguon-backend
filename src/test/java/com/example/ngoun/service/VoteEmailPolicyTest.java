package com.example.ngoun.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoteEmailPolicyTest {

    private final VoteEmailPolicy policy = new VoteEmailPolicy("aims-cameroon.org, facsciences-uy1.cm");

    @Test
    void mainstreamProvidersAndExtraDomainsAreAccepted() {
        for (String e : new String[]{"a@gmail.com", "a@icloud.com", "a@yahoo.fr", "a@hotmail.fr", "a@outlook.com", "a@aims-cameroon.org"}) {
            assertNull(policy.refusal(e), e);
        }
    }

    @Test
    void throwawayDomainsAreRefusedWithoutSuggestion() {
        for (String e : new String[]{"x@sucote.com", "x@rlburg.com", "x@thinkatime.com", "x@yopmail.com", "x@matzava.com", "x@newglen.com"}) {
            String r = policy.refusal(e);
            assertNotNull(r, e);
            assertTrue(r.contains("n'est pas acceptée"), e + " -> " + r);
        }
    }

    @Test
    void placeholderDomainsAreRefused() {
        // Nobody who typed these ever confirmed a code; "email.com" is usually a mistyped gmail.com.
        assertNotNull(policy.refusal("x@email.com"));
        assertNotNull(policy.refusal("x@mail.com"));
    }

    @Test
    void typosGetASuggestion() {
        assertEquals("gmail.com", VoteEmailPolicy.suggest("gmail.comm"));
        assertEquals("gmail.com", VoteEmailPolicy.suggest("gmai.com"));
        assertEquals("gmail.com", VoteEmailPolicy.suggest("68gmail.com"));
        assertEquals("gmail.com", VoteEmailPolicy.suggest("gmail.cm"));
        assertEquals("icloud.com", VoteEmailPolicy.suggest("iclou.com"));
        assertEquals("icloud.com", VoteEmailPolicy.suggest("icloud.col"));
        assertEquals("yahoo.fr", VoteEmailPolicy.suggest("yaho.fr"));
        assertTrue(policy.refusal("jean@gmial.com").contains("jean@gmail.com"));
    }

    @Test
    void aliasesCollapseToOneInbox() {
        assertEquals("jeandupont@gmail.com", VoteEmailPolicy.canonical("jean.dupont+3@gmail.com"));
        assertEquals("jeandupont@gmail.com", VoteEmailPolicy.canonical("j.e.a.n.dupont@googlemail.com"));
        assertEquals("jean.dupont@icloud.com", VoteEmailPolicy.canonical("jean.dupont+vote@icloud.com"));
        assertEquals("jean@yahoo.fr", VoteEmailPolicy.canonical("jean@yahoo.fr"));
    }
}
