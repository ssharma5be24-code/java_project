package com.parksmart.model;

import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Immutable result of a billing calculation ({@link com.parksmart.service.BillingService}).
 * Shown on the exit page before payment and recomputed on the server at checkout.
 */
public final class BillQuote {

    private final LocalDateTime entryTime;
    private final LocalDateTime exitTime;
    private final Duration duration;
    private final int billedHours;
    private final BigDecimal hourlyRate;
    private final BigDecimal amount;

    public BillQuote(LocalDateTime entryTime, LocalDateTime exitTime, Duration duration,
                     int billedHours, BigDecimal hourlyRate, BigDecimal amount) {
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.duration = duration;
        this.billedHours = billedHours;
        this.hourlyRate = hourlyRate;
        this.amount = amount;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public Duration getDuration() {
        return duration;
    }

    public int getBilledHours() {
        return billedHours;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    /** e.g. {@code "2 h 15 min"}. */
    public String getDurationText() {
        return Formats.duration(duration);
    }

    public String getEntryTimeText() {
        return Formats.dateTime(entryTime);
    }

    public String getExitTimeText() {
        return Formats.dateTime(exitTime);
    }

    public String getHourlyRateText() {
        return Formats.inr(hourlyRate);
    }

    public String getAmountText() {
        return Formats.inr(amount);
    }
}
