package com.parksmart.enums;

/** Lifecycle of a parking ticket: ACTIVE while parked, COMPLETED after paid exit. */
public enum TicketStatus {
    ACTIVE("Active"),
    COMPLETED("Completed");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
