package com.parksmart.model;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;

import java.time.LocalDateTime;
import java.util.List;

/** A car needs at least a MEDIUM slot; it falls back to LARGE when no MEDIUM slot is free. */
public class Car extends Vehicle {

    /** Immutable and shared: the preference order never changes. */
    private static final List<SlotType> COMPATIBLE = List.of(SlotType.MEDIUM, SlotType.LARGE);

    public Car(Long id, String registrationNumber, String customerName, LocalDateTime createdAt) {
        super(id, registrationNumber, customerName, createdAt);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.CAR;
    }

    @Override
    public List<SlotType> getCompatibleSlotTypes() {
        return COMPATIBLE;
    }
}
