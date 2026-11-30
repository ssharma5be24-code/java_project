package com.parksmart.service;

import com.parksmart.model.BillQuote;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The ONLY place in the code base that calculates parking fees.
 * <p>
 * Rule: every started hour is charged, with a minimum of one hour.
 * {@code billedHours = max(1, ceil(seconds / 3600))}, {@code amount = hourlyRate x billedHours}
 * rounded to 2 decimals (HALF_UP). Example: a car parked 2 h 15 min at ₹40/h pays 3 x 40 = ₹120.00.
 */
public class BillingService {

    private static final long SECONDS_PER_HOUR = 3600;

    public BillQuote quote(LocalDateTime entry, LocalDateTime exit, BigDecimal hourlyRate) {
        if (entry == null || exit == null || hourlyRate == null) {
            throw new IllegalArgumentException("entry, exit and hourlyRate are required");
        }
        if (exit.isBefore(entry)) {
            throw new IllegalArgumentException("exit time " + exit + " is before entry time " + entry);
        }
        if (hourlyRate.signum() <= 0) {
            throw new IllegalArgumentException("hourly rate must be positive");
        }
        Duration duration = Duration.between(entry, exit);
        long seconds = duration.getSeconds();
        // ceil(seconds / 3600) with integer arithmetic (avoids floating point)
        long hours = (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR;
        int billedHours = (int) Math.max(1, hours);
        BigDecimal amount = hourlyRate.multiply(BigDecimal.valueOf(billedHours)).setScale(2, RoundingMode.HALF_UP);
        return new BillQuote(entry, exit, duration, billedHours, hourlyRate.setScale(2, RoundingMode.HALF_UP), amount);
    }
}
