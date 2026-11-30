package com.parksmart.model;

import com.parksmart.util.Formats;

import java.math.BigDecimal;

/** Headline numbers for the dashboard KPI cards (data transfer object). */
public class DashboardStats {

    private final int totalSlots;
    private final int occupiedSlots;
    private final int availableSlots;
    private final int maintenanceSlots;
    private final long vehiclesServed;
    private final BigDecimal totalRevenue;
    private final BigDecimal todayRevenue;
    private final long todayVehicles;

    public DashboardStats(int totalSlots, int occupiedSlots, int availableSlots, int maintenanceSlots,
                          long vehiclesServed, BigDecimal totalRevenue, BigDecimal todayRevenue, long todayVehicles) {
        this.totalSlots = totalSlots;
        this.occupiedSlots = occupiedSlots;
        this.availableSlots = availableSlots;
        this.maintenanceSlots = maintenanceSlots;
        this.vehiclesServed = vehiclesServed;
        this.totalRevenue = totalRevenue;
        this.todayRevenue = todayRevenue;
        this.todayVehicles = todayVehicles;
    }

    public int getTotalSlots() {
        return totalSlots;
    }

    public int getOccupiedSlots() {
        return occupiedSlots;
    }

    public int getAvailableSlots() {
        return availableSlots;
    }

    public int getMaintenanceSlots() {
        return maintenanceSlots;
    }

    /** Vehicles parked right now = occupied slots (one ACTIVE ticket per occupied slot). */
    public int getParkedNow() {
        return occupiedSlots;
    }

    public double getOccupancyPercent() {
        return totalSlots == 0 ? 0.0 : Math.round(occupiedSlots * 1000.0 / totalSlots) / 10.0;
    }

    public long getVehiclesServed() {
        return vehiclesServed;
    }

    public long getTodayVehicles() {
        return todayVehicles;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public BigDecimal getTodayRevenue() {
        return todayRevenue;
    }

    public String getTotalRevenueText() {
        return Formats.inr(totalRevenue);
    }

    public String getTodayRevenueText() {
        return Formats.inr(todayRevenue);
    }
}
