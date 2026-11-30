package com.parksmart.enums;

import com.parksmart.exception.InvalidVehicleException;

/**
 * The kinds of vehicle the facility accepts.
 * <p>
 * Stored in the database as the constant name ({@code BIKE}, {@code CAR}, {@code TRUCK}),
 * which keeps the SQL CHECK constraints and {@link Enum#valueOf} in sync.
 */
public enum VehicleType {
    BIKE("Bike", "bi-bicycle"),
    CAR("Car", "bi-car-front"),
    TRUCK("Truck", "bi-truck");

    private final String label;
    private final String icon;

    VehicleType(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    /** Bootstrap Icons class used by the views. */
    public String getIcon() {
        return icon;
    }

    /**
     * Parses user input (case-insensitive) into a vehicle type.
     *
     * @throws InvalidVehicleException if the value is blank or not a known type
     */
    public static VehicleType fromString(String value) throws InvalidVehicleException {
        if (value == null || value.isBlank()) {
            throw new InvalidVehicleException("Please select a vehicle type.");
        }
        try {
            return VehicleType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidVehicleException("Unknown vehicle type: " + value.trim());
        }
    }
}
