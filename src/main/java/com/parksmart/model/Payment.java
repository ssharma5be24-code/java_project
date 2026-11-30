package com.parksmart.model;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A (simulated) payment for exactly one ticket. The reference holds a UPI transaction
 * id, the last four card digits or a cash change note - never a full card number.
 */
public class Payment {

    private final Long paymentId;
    private final long ticketId;
    private final BigDecimal amount;
    private final PaymentMethodType method;
    private final String reference;
    private final LocalDateTime paymentTime;
    private final String status;

    public Payment(Long paymentId, long ticketId, BigDecimal amount, PaymentMethodType method,
                   String reference, LocalDateTime paymentTime, String status) {
        this.paymentId = paymentId;
        this.ticketId = ticketId;
        this.amount = amount;
        this.method = method;
        this.reference = reference;
        this.paymentTime = paymentTime;
        this.status = status;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public long getTicketId() {
        return ticketId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethodType getMethod() {
        return method;
    }

    public String getReference() {
        return reference;
    }

    public LocalDateTime getPaymentTime() {
        return paymentTime;
    }

    public String getStatus() {
        return status;
    }

    public String getAmountText() {
        return Formats.inr(amount);
    }

    public String getPaymentTimeText() {
        return Formats.dateTime(paymentTime);
    }

    /** Receipt number shown to the customer, e.g. {@code RCPT-000017}. */
    public String getReceiptNumber() {
        return paymentId == null ? "—" : "RCPT-" + String.format("%06d", paymentId);
    }
}
