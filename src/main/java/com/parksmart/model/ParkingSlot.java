package com.parksmart.model;

import com.parksmart.enums.SlotStatus;
import com.parksmart.enums.SlotType;

/**
 * One parking space on a floor, e.g. {@code F1-S07}.
 * <p>
 * When loaded for the layout page it also carries the registration number and ticket
 * id of the vehicle currently parked in it (null when free).
 */
public class ParkingSlot {

    private final int slotId;
    private final String slotCode;
    private final int floorId;
    private final int floorNumber;
    private final String floorName;
    private final int slotNumber;
    private final SlotType slotType;
    private final SlotStatus status;
    private final String currentRegistration;
    private final Long currentTicketId;

    public ParkingSlot(int slotId, String slotCode, int floorId, int floorNumber, String floorName,
                       int slotNumber, SlotType slotType, SlotStatus status) {
        this(slotId, slotCode, floorId, floorNumber, floorName, slotNumber, slotType, status, null, null);
    }

    public ParkingSlot(int slotId, String slotCode, int floorId, int floorNumber, String floorName,
                       int slotNumber, SlotType slotType, SlotStatus status,
                       String currentRegistration, Long currentTicketId) {
        this.slotId = slotId;
        this.slotCode = slotCode;
        this.floorId = floorId;
        this.floorNumber = floorNumber;
        this.floorName = floorName;
        this.slotNumber = slotNumber;
        this.slotType = slotType;
        this.status = status;
        this.currentRegistration = currentRegistration;
        this.currentTicketId = currentTicketId;
    }

    public boolean isAvailable() {
        return status == SlotStatus.AVAILABLE;
    }

    public boolean isOccupied() {
        return status == SlotStatus.OCCUPIED;
    }

    public boolean isMaintenance() {
        return status == SlotStatus.MAINTENANCE;
    }

    public int getSlotId() {
        return slotId;
    }

    public String getSlotCode() {
        return slotCode;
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

    public int getSlotNumber() {
        return slotNumber;
    }

    public SlotType getSlotType() {
        return slotType;
    }

    public SlotStatus getStatus() {
        return status;
    }

    public String getCurrentRegistration() {
        return currentRegistration;
    }

    public Long getCurrentTicketId() {
        return currentTicketId;
    }

    public String getCurrentTicketCode() {
        return currentTicketId == null ? null : com.parksmart.util.TicketCodes.format(currentTicketId);
    }

    @Override
    public String toString() {
        return slotCode + "(" + slotType + "," + status + ")";
    }
}
