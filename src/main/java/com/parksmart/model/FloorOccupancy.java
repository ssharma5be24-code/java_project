package com.parksmart.model;

/** Per-floor slot counts for charts (data transfer object). */
public class FloorOccupancy {

    private final int floorNumber;
    private final String floorName;
    private final int total;
    private final int occupied;
    private final int available;
    private final int maintenance;

    public FloorOccupancy(int floorNumber, String floorName, int total, int occupied, int available, int maintenance) {
        this.floorNumber = floorNumber;
        this.floorName = floorName;
        this.total = total;
        this.occupied = occupied;
        this.available = available;
        this.maintenance = maintenance;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public String getFloorName() {
        return floorName;
    }

    public int getTotal() {
        return total;
    }

    public int getOccupied() {
        return occupied;
    }

    public int getAvailable() {
        return available;
    }

    public int getMaintenance() {
        return maintenance;
    }

    public double getOccupancyPercent() {
        return total == 0 ? 0.0 : Math.round(occupied * 1000.0 / total) / 10.0;
    }
}
