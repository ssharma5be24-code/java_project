package com.parksmart.util;

import com.parksmart.exception.InvalidTicketException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts between the numeric ticket id stored in MySQL and the human-friendly
 * ticket code printed on tickets, e.g. {@code 42 <-> "PS-000042"}.
 */
public final class TicketCodes {

    private static final String PREFIX = "PS-";
    /** Accepts "PS-000042", "ps-42", "PS42" or just "42". */
    private static final Pattern CODE = Pattern.compile("^(?:PS-?)?0*(\\d{1,12})$", Pattern.CASE_INSENSITIVE);

    private TicketCodes() {
    }

    public static String format(long id) {
        return PREFIX + String.format("%06d", id);
    }

    /**
     * @return the ticket id
     * @throws InvalidTicketException if the text is not a ticket code
     */
    public static long parse(String code) throws InvalidTicketException {
        if (code == null || code.isBlank()) {
            throw new InvalidTicketException("Please enter a ticket code.");
        }
        Matcher m = CODE.matcher(code.trim().replace(" ", ""));
        if (!m.matches()) {
            throw new InvalidTicketException("'" + code.trim() + "' is not a valid ticket code (expected e.g. PS-000042).");
        }
        long id = Long.parseLong(m.group(1));
        if (id <= 0) {
            throw new InvalidTicketException("Ticket number must be positive.");
        }
        return id;
    }

    /**
     * Decides whether exit-page search text is meant as a ticket code (rather than a
     * registration number): it either starts with "PS-" or consists of digits only.
     * "PS000042" without the hyphen is NOT treated as a ticket, because it is also a
     * syntactically valid registration number.
     */
    public static boolean looksLikeTicketCode(String text) {
        if (text == null) {
            return false;
        }
        String t = text.trim().toUpperCase();
        return t.matches("^PS-\\s*\\d{1,12}$") || t.matches("^\\d{1,12}$");
    }
}
