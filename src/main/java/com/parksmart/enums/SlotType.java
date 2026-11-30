package com.parksmart.enums;

/**
 * Physical size of a parking slot. A vehicle may only park in a compatible size
 * (see {@link com.parksmart.model.Vehicle#getCompatibleSlotTypes()}).
 */
public enum SlotType {
    SMALL("Small", "S"),
    MEDIUM("Medium", "M"),
    LARGE("Large", "L");

    private final String label;
    private final String shortCode;

    SlotType(String label, String shortCode) {
        this.label = label;
        this.shortCode = shortCode;
    }

    public String getLabel() {
        return label;
    }

    /** One-letter badge shown on slot tiles. */
    public String getShortCode() {
        return shortCode;
    }
}
