package com.parksmart.model;

import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Revenue and number of completed visits on one calendar day (data transfer object). */
public class DailyRevenue {

    private final LocalDate date;
    private final BigDecimal amount;
    private final long tickets;

    public DailyRevenue(LocalDate date, BigDecimal amount, long tickets) {
        this.date = date;
        this.amount = amount;
        this.tickets = tickets;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public long getTickets() {
        return tickets;
    }

    public String getLabel() {
        return Formats.shortDay(date);
    }

    public String getAmountText() {
        return Formats.inr(amount);
    }
}
