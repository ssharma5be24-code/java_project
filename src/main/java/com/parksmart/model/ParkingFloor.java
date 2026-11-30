package com.parksmart.model;

import com.parksmart.enums.SlotStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A floor of the parking facility. It <b>owns</b> its slots (composition): the slot
 * list is created and managed by the floor and only exposed read-only.
 */
public class ParkingFloor {

    private final int floorId;
    private final int floorNumber;
    private final String floorName;
    /** ArrayList: slots are appended in slot-number order and iterated for the grid. */
    private final List<ParkingSlot> slots = new ArrayList<>();

    public ParkingFloor(int floorId, int floorNumber, String floorName) {
        this.floorId = floorId;
        this.floorNumber = floorNumber;
        this.floorName = floorName;
    }

    public void addSlot(ParkingSlot slot) {
        if (slot.getFloorId() != floorId) {
            throw new IllegalArgumentException("Slot " + slot.getSlotCode() + " does not belong to floor " + floorNumber);
        }
        slots.add(slot);
    }

    public List<ParkingSlot> getSlots() {
        return Collections.unmodifiableList(slots);
    }

    public int getTotalCount() {
        return slots.size();
    }

    public int availableCount() {
        return count(SlotStatus.AVAILABLE);
    }

    public int occupiedCount() {
        return count(SlotStatus.OCCUPIED);
    }

    public int maintenanceCount() {
        return count(SlotStatus.MAINTENANCE);
    }

    /** Occupied slots as a percentage of all slots on this floor (0-100, one decimal). */
    public double occupancyPercent() {
        if (slots.isEmpty()) {
            return 0.0;
        }
        return Math.round(occupiedCount() * 1000.0 / slots.size()) / 10.0;
    }

    private int count(SlotStatus status) {
        int n = 0;
        for (ParkingSlot s : slots) {
            if (s.getStatus() == status) {
                n++;
            }
        }
        return n;
    }

    // Bean-style aliases so JSP EL (${floor.availableCount}) can read them.
    public int getAvailableCount() {
        return availableCount();
    }

    public int getOccupiedCount() {
        return occupiedCount();
    }

    public int getMaintenanceCount() {
        return maintenanceCount();
    }

    public double getOccupancyPercent() {
        return occupancyPercent();
    }

    public int getFloorId() {
        return floorId;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public String getFloorName() {
        return floorName;
    }
}
