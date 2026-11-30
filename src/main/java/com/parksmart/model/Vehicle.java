package com.parksmart.model;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Abstract base class of all vehicles (abstraction + inheritance).
 * <p>
 * Each subclass ({@link Bike}, {@link Car}, {@link Truck}) declares which slot sizes it
 * fits in, <b>in order of preference</b>. The allocation algorithm uses that order to
 * give each vehicle the smallest suitable slot ("best fit"). Fields are private and
 * exposed through getters only (encapsulation). Hourly rates are deliberately NOT
 * stored here: they live in the {@code parking_rates} table so they can change
 * without recompiling.
 */
public abstract class Vehicle {

    private final Long id;
    private final String registrationNumber;
    private final String customerName;
    private final LocalDateTime createdAt;

    protected Vehicle(Long id, String registrationNumber, String customerName, LocalDateTime createdAt) {
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw new IllegalArgumentException("registrationNumber is required");
        }
        this.id = id;
        this.registrationNumber = registrationNumber;
        this.customerName = customerName;
        this.createdAt = createdAt;
    }

    /** The concrete type of this vehicle (polymorphic). */
    public abstract VehicleType getType();

    /** Slot sizes this vehicle fits into, best (smallest) first. */
    public abstract List<SlotType> getCompatibleSlotTypes();

    /** True if this vehicle physically fits into a slot of the given size. */
    public boolean canParkIn(SlotType slotType) {
        return slotType != null && getCompatibleSlotTypes().contains(slotType);
    }

    public Long getId() {
        return id;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return getType() + " " + registrationNumber;
    }
}
