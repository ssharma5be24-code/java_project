package com.parksmart.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Display formatting shared by models and views (money in INR, dates, durations).
 * <p>
 * JSTL's {@code fmt:formatDate} only understands the old {@code java.util.Date}, so
 * the models expose pre-formatted text getters built with these helpers instead.
 */
public final class Formats {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private Formats() {
    }

    /**
     * Formats an amount as Indian Rupees with Indian digit grouping,
     * e.g. {@code ₹1,234.00} and {@code ₹1,23,456.50} (lakh grouping).
     * Implemented by hand because {@code java.text.DecimalFormat} supports only one
     * grouping size, and this keeps the output independent of the JVM's locale data.
     */
    public static String inr(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        BigDecimal scaled = amount.setScale(2, RoundingMode.HALF_UP);
        String sign = scaled.signum() < 0 ? "-" : "";
        String plain = scaled.abs().toPlainString();          // e.g. "123456.50"
        int dot = plain.indexOf('.');
        String integer = plain.substring(0, dot);
        String fraction = plain.substring(dot);               // ".50"
        StringBuilder grouped = new StringBuilder();
        int len = integer.length();
        if (len <= 3) {
            grouped.append(integer);
        } else {
            String head = integer.substring(0, len - 3);
            String last3 = integer.substring(len - 3);
            // groups of two digits from the right for everything before the last three
            int firstGroup = head.length() % 2 == 0 ? 2 : 1;
            grouped.append(head, 0, firstGroup);
            for (int i = firstGroup; i < head.length(); i += 2) {
                grouped.append(',').append(head, i, i + 2);
            }
            grouped.append(',').append(last3);
        }
        return sign + "₹" + grouped + fraction;
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "—" : DATE_TIME.format(t);
    }

    public static String date(LocalDate d) {
        return d == null ? "—" : DATE.format(d);
    }

    public static String shortDay(LocalDate d) {
        return d == null ? "" : SHORT_DAY.format(d);
    }

    /** Human readable duration such as {@code "2 h 15 min"} or {@code "45 min"}. */
    public static String duration(Duration d) {
        if (d == null) {
            return "—";
        }
        long totalMinutes = Math.max(0, d.toMinutes());
        long days = totalMinutes / (24 * 60);
        long hours = (totalMinutes / 60) % 24;
        long minutes = totalMinutes % 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append(" d ");
        }
        if (days > 0 || hours > 0) {
            sb.append(hours).append(" h ");
        }
        sb.append(minutes).append(" min");
        return sb.toString();
    }

    public static String duration(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            return "—";
        }
        return duration(Duration.between(from, to));
    }
}
