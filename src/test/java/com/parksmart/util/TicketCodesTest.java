package com.parksmart.util;

import com.parksmart.exception.InvalidTicketException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketCodesTest {

    @Test
    void formatPadsToSixDigits() {
        assertEquals("PS-000042", TicketCodes.format(42));
        assertEquals("PS-1234567", TicketCodes.format(1234567));
    }

    @Test
    void parseAcceptsSeveralSpellings() throws Exception {
        assertEquals(42, TicketCodes.parse("PS-000042"));
        assertEquals(42, TicketCodes.parse("ps-000042"));
        assertEquals(42, TicketCodes.parse("PS-42"));
        assertEquals(42, TicketCodes.parse("42"));
        assertEquals(42, TicketCodes.parse(" PS-42 "));
    }

    @Test
    void parseRejectsGarbage() {
        assertThrows(InvalidTicketException.class, () -> TicketCodes.parse(""));
        assertThrows(InvalidTicketException.class, () -> TicketCodes.parse(null));
        assertThrows(InvalidTicketException.class, () -> TicketCodes.parse("PS-ABC"));
        assertThrows(InvalidTicketException.class, () -> TicketCodes.parse("PS-0"));
        assertThrows(InvalidTicketException.class, () -> TicketCodes.parse("-5"));
    }

    @Test
    void roundTrip() throws Exception {
        for (long id : new long[]{1, 9, 99999, 1000000}) {
            assertEquals(id, TicketCodes.parse(TicketCodes.format(id)));
        }
    }

    @Test
    void looksLikeTicketCodeDistinguishesRegistrations() {
        assertTrue(TicketCodes.looksLikeTicketCode("PS-000042"));
        assertTrue(TicketCodes.looksLikeTicketCode("42"));
        assertFalse(TicketCodes.looksLikeTicketCode("PB10AB1234"));
        assertFalse(TicketCodes.looksLikeTicketCode("PS000042")); // also a valid registration
    }
}
