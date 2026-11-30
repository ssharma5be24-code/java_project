package com.parksmart.model;

import com.parksmart.enums.TicketStatus;
import com.parksmart.util.Formats;
import com.parksmart.util.TicketCodes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A single parking visit. It is <b>associated</b> with one {@link Vehicle} and one
 * {@link ParkingSlot} (it refers to them but does not own them).
 * <p>
 * Billing fields ({@code billedHours}, {@code hourlyRate}, {@code totalAmount}) are null
 * while the ticket is ACTIVE and are filled in at checkout. The rate is a snapshot, so
 * later tariff changes never alter old bills.
 */
public class ParkingTicket {

    private final long ticketId;
    private final Vehicle vehicle;
    private final ParkingSlot slot;
    private final LocalDateTime entryTime;
    private final LocalDateTime exitTime;
    private final TicketStatus status;
    private final Integer billedHours;
    private final BigDecimal hourlyRate;
    private final BigDecimal totalAmount;

    public ParkingTicket(long ticketId, Vehicle vehicle, ParkingSlot slot, LocalDateTime entryTime,
                         LocalDateTime exitTime, TicketStatus status, Integer billedHours,
                         BigDecimal hourlyRate, BigDecimal totalAmount) {
        this.ticketId = ticketId;
        this.vehicle = vehicle;
        this.slot = slot;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.status = status;
        this.billedHours = billedHours;
        this.hourlyRate = hourlyRate;
        this.totalAmount = totalAmount;
    }

    public String getTicketCode() {
        return TicketCodes.format(ticketId);
    }

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    public long getTicketId() {
        return ticketId;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public ParkingSlot getSlot() {
        return slot;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Integer getBilledHours() {
        return billedHours;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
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

    public String getTotalAmountText() {
        return Formats.inr(totalAmount);
    }

    public String getDurationText() {
        return exitTime == null ? "—" : Formats.duration(entryTime, exitTime);
    }
}
