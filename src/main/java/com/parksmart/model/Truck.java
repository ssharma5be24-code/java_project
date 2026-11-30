package com.parksmart.model;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;

import java.time.LocalDateTime;
import java.util.List;

/** A truck fits only LARGE slots. */
public class Truck extends Vehicle {

    /** Immutable and shared: the preference order never changes. */
    private static final List<SlotType> COMPATIBLE = List.of(SlotType.LARGE);

    public Truck(Long id, String registrationNumber, String customerName, LocalDateTime createdAt) {
        super(id, registrationNumber, customerName, createdAt);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.TRUCK;
    }

    @Override
    public List<SlotType> getCompatibleSlotTypes() {
        return COMPATIBLE;
    }
}
