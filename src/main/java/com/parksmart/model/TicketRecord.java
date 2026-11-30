package com.parksmart.model;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.util.Formats;
import com.parksmart.util.TicketCodes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One flattened row of the Records table (ticket + vehicle + slot + payment), read
 * by a single JOIN query instead of building full object graphs.
 */
public class TicketRecord {

    private final long ticketId;
    private final String registrationNumber;
    private final VehicleType vehicleType;
    private final String customerName;
    private final String slotCode;
    private final String floorName;
    private final LocalDateTime entryTime;
    private final LocalDateTime exitTime;
    private final TicketStatus status;
    private final BigDecimal totalAmount;
    private final PaymentMethodType paymentMethod;
    /** Set by the service: exit time for completed tickets, "now" for active ones. */
    private LocalDateTime referenceTime;

    public TicketRecord(long ticketId, String registrationNumber, VehicleType vehicleType, String customerName,
                        String slotCode, String floorName, LocalDateTime entryTime, LocalDateTime exitTime,
                        TicketStatus status, BigDecimal totalAmount, PaymentMethodType paymentMethod) {
        this.ticketId = ticketId;
        this.registrationNumber = registrationNumber;
        this.vehicleType = vehicleType;
        this.customerName = customerName;
        this.slotCode = slotCode;
        this.floorName = floorName;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.status = status;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.referenceTime = exitTime;
    }

    /** Lets active tickets show a duration measured up to "now". */
    public void setReferenceTime(LocalDateTime now) {
        this.referenceTime = exitTime != null ? exitTime : now;
    }

    public String getTicketCode() {
        return TicketCodes.format(ticketId);
    }

    public long getTicketId() {
        return ticketId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getSlotCode() {
        return slotCode;
    }

    public String getFloorName() {
        return floorName;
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

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public PaymentMethodType getPaymentMethod() {
        return paymentMethod;
    }

    public String getEntryTimeText() {
        return Formats.dateTime(entryTime);
    }

    public String getExitTimeText() {
        return Formats.dateTime(exitTime);
    }

    public String getDurationText() {
        return Formats.duration(entryTime, referenceTime);
    }

    /** Seconds parked so far (up to exit, or "now" for active tickets) - drives the live counter. */
    public long getElapsedSeconds() {
        return entryTime == null || referenceTime == null ? 0
                : Math.max(0, java.time.Duration.between(entryTime, referenceTime).getSeconds());
    }

    public String getTotalAmountText() {
        return Formats.inr(totalAmount);
    }
}
