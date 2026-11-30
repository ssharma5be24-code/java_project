package com.parksmart.model;

import com.parksmart.enums.VehicleType;
import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Hourly tariff for one vehicle type, as stored in {@code parking_rates}. */
public class ParkingRate {

    private final VehicleType vehicleType;
    private final BigDecimal hourlyRate;
    private final LocalDateTime updatedAt;

    public ParkingRate(VehicleType vehicleType, BigDecimal hourlyRate, LocalDateTime updatedAt) {
        this.vehicleType = vehicleType;
        this.hourlyRate = hourlyRate;
        this.updatedAt = updatedAt;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getHourlyRateText() {
        return Formats.inr(hourlyRate);
    }
}
