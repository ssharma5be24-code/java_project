package com.parksmart.model;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;

import java.time.LocalDateTime;
import java.util.List;

/** A two-wheeler fits any slot, so it prefers SMALL and falls back to MEDIUM, then LARGE. */
public class Bike extends Vehicle {

    /** Immutable and shared: the preference order never changes. */
    private static final List<SlotType> COMPATIBLE = List.of(SlotType.SMALL, SlotType.MEDIUM, SlotType.LARGE);

    public Bike(Long id, String registrationNumber, String customerName, LocalDateTime createdAt) {
        super(id, registrationNumber, customerName, createdAt);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.BIKE;
    }

    @Override
    public List<SlotType> getCompatibleSlotTypes() {
        return COMPATIBLE;
    }
}
