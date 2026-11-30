package com.parksmart.service.payment;

/**
 * Raw payment inputs from the exit form. Which fields matter depends on the method:
 * cash uses {@code amountTendered}, UPI and card use {@code reference}.
 * Values are kept as the user typed them; each {@link PaymentMethod} validates its own.
 */
public class PaymentDetails {

    private final String reference;
    private final String amountTendered;

    public PaymentDetails(String reference, String amountTendered) {
        this.reference = reference == null ? null : reference.trim();
        this.amountTendered = amountTendered == null ? null : amountTendered.trim();
    }

    public String getReference() {
        return reference;
    }

    public String getAmountTendered() {
        return amountTendered;
    }
}
