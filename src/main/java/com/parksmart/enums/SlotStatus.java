package com.parksmart.enums;

/**
 * Current state of a parking slot. MAINTENANCE slots are never allocated.
 * OCCUPIED is always changed in the same transaction as the parking ticket.
 */
public enum SlotStatus {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    MAINTENANCE("Maintenance");

    private final String label;

    SlotStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
