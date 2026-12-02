package com.example.ngoun.votestats;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class VoteSuspicionTest {

    @Test
    void flagsThrowawaysDuplicatesAndRareDomains() {
        List<VoteSuspicion.Row> rows = new ArrayList<>();
        long id = 1;
        for (int i = 0; i < 5; i++) rows.add(new VoteSuspicion.Row(id++, "bot" + i + "@sucote.com", "MISS"));      // 1-5
        rows.add(new VoteSuspicion.Row(id++, "student@facsciences-uy1.cm", "MISS"));                              // 6
        rows.add(new VoteSuspicion.Row(id++, "jean.dupont@gmail.com", "MISTER"));                                 // 7
        rows.add(new VoteSuspicion.Row(id++, "jeandupont+2@gmail.com", "MISTER"));                                // 8
        rows.add(new VoteSuspicion.Row(id++, "jeandupont@gmail.com", "MISS"));                                    // 9: other category
        rows.add(new VoteSuspicion.Row(id++, "marie@icloud.com", "MISS"));                                        // 10

        Map<Long, VoteSuspicion.Flag> f = VoteSuspicion.compute(rows);

        for (long i = 1; i <= 5; i++) assertEquals(VoteSuspicion.Flag.THROWAWAY, f.get(i));
        assertEquals(VoteSuspicion.Flag.OTHER_DOMAIN, f.get(6L));
        assertFalse(VoteSuspicion.Flag.OTHER_DOMAIN.suspect);
        assertNull(f.get(7L), "the first vote of an inbox stays clean");
        assertEquals(VoteSuspicion.Flag.DUPLICATE, f.get(8L));
        assertNull(f.get(9L), "one vote per category is allowed");
        assertNull(f.get(10L));
    }
}
