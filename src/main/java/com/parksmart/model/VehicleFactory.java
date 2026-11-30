package com.parksmart.model;

import com.parksmart.enums.VehicleType;

import java.time.LocalDateTime;

/**
 * Factory that hides which {@link Vehicle} subclass is created for a {@link VehicleType}.
 * Callers (services, repositories) only ever deal with the abstract {@code Vehicle}.
 */
public final class VehicleFactory {

    private VehicleFactory() {
    }

    /** Creates a new, not-yet-saved vehicle. */
    public static Vehicle create(VehicleType type, String registrationNumber, String customerName) {
        return create(type, null, registrationNumber, customerName, null);
    }

    /** Re-creates a vehicle loaded from the database. */
    public static Vehicle create(VehicleType type, Long id, String registrationNumber,
                                 String customerName, LocalDateTime createdAt) {
        if (type == null) {
            throw new IllegalArgumentException("vehicle type is required");
        }
        // The switch expression is exhaustive: adding a new VehicleType without a
        // subclass here becomes a compile error.
        return switch (type) {
            case BIKE -> new Bike(id, registrationNumber, customerName, createdAt);
            case CAR -> new Car(id, registrationNumber, customerName, createdAt);
            case TRUCK -> new Truck(id, registrationNumber, customerName, createdAt);
        };
    }
}
