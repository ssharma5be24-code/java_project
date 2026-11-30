package com.parksmart.enums;

/**
 * Supported (simulated) payment methods. Each has a matching
 * {@link com.parksmart.service.payment.PaymentMethod} strategy.
 */
public enum PaymentMethodType {
    CASH("Cash", "bi-cash-coin"),
    UPI("UPI", "bi-qr-code"),
    CARD("Card", "bi-credit-card");

    private final String label;
    private final String icon;

    PaymentMethodType(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }
}
