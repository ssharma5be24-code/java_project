package com.parksmart.service;

import com.parksmart.enums.SlotStatus;
import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;
import com.parksmart.model.ParkingSlot;
import com.parksmart.model.Vehicle;
import com.parksmart.model.VehicleFactory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests of the best-fit allocation algorithm (no database). */
class ParkingAllocationServiceTest {

    private final ParkingAllocationService service = new ParkingAllocationService();
    private int nextId = 1;

    private ParkingSlot slot(int floor, int number, SlotType type, SlotStatus status) {
        return new ParkingSlot(nextId++, String.format("F%d-S%02d", floor, number), floor, floor,
                "Floor " + floor, number, type, status);
    }

    private ParkingSlot free(int floor, int number, SlotType type) {
        return slot(floor, number, type, SlotStatus.AVAILABLE);
    }

    private static Vehicle v(VehicleType type) {
        return VehicleFactory.create(type, "PB10AB1234", null);
    }

    private String pick(VehicleType type, List<ParkingSlot> slots) {
        return service.selectBestSlot(v(type), slots).map(ParkingSlot::getSlotCode).orElse("NONE");
    }

    @Test
    void bikeGetsSmallSlotFirst() {
        List<ParkingSlot> slots = List.of(free(1, 17, SlotType.LARGE), free(1, 9, SlotType.MEDIUM), free(2, 1, SlotType.SMALL));
        assertEquals("F2-S01", pick(VehicleType.BIKE, slots), "a SMALL slot on a higher floor beats MEDIUM/LARGE");
    }

    @Test
    void bikeFallsBackToMediumThenLarge() {
        assertEquals("F1-S09", pick(VehicleType.BIKE, List.of(free(1, 17, SlotType.LARGE), free(1, 9, SlotType.MEDIUM))));
        assertEquals("F1-S17", pick(VehicleType.BIKE, List.of(free(1, 17, SlotType.LARGE))));
    }

    @Test
    void carGetsMediumSlot() {
        List<ParkingSlot> slots = List.of(free(1, 1, SlotType.SMALL), free(1, 17, SlotType.LARGE), free(3, 10, SlotType.MEDIUM));
        assertEquals("F3-S10", pick(VehicleType.CAR, slots));
    }

    @Test
    void carFallsBackToLargeAndNeverSmall() {
        assertEquals("F2-S18", pick(VehicleType.CAR, List.of(free(1, 1, SlotType.SMALL), free(2, 18, SlotType.LARGE))));
        assertEquals("NONE", pick(VehicleType.CAR, List.of(free(1, 1, SlotType.SMALL))));
    }

    @Test
    void truckGetsLargeOnly() {
        assertEquals("F3-S20", pick(VehicleType.TRUCK,
                List.of(free(1, 1, SlotType.SMALL), free(1, 9, SlotType.MEDIUM), free(3, 20, SlotType.LARGE))));
    }

    @Test
    void truckGetsNothingWhenOnlySmallAndMediumFree() {
        Optional<ParkingSlot> r = service.selectBestSlot(v(VehicleType.TRUCK),
                List.of(free(1, 1, SlotType.SMALL), free(1, 9, SlotType.MEDIUM)));
        assertTrue(r.isEmpty());
    }

    @Test
    void occupiedAndMaintenanceSlotsAreNeverChosen() {
        List<ParkingSlot> slots = List.of(
                slot(1, 1, SlotType.SMALL, SlotStatus.OCCUPIED),
                slot(1, 2, SlotType.SMALL, SlotStatus.MAINTENANCE),
                slot(1, 17, SlotType.LARGE, SlotStatus.OCCUPIED),
                free(3, 18, SlotType.LARGE));
        assertEquals("F3-S18", pick(VehicleType.BIKE, slots));
        assertEquals("NONE", pick(VehicleType.TRUCK, List.of(slot(1, 17, SlotType.LARGE, SlotStatus.MAINTENANCE))));
    }

    @Test
    void tieBreakIsLowestFloorThenLowestSlotNumber() {
        List<ParkingSlot> slots = new ArrayList<>(List.of(
                free(3, 9, SlotType.MEDIUM), free(2, 12, SlotType.MEDIUM), free(2, 10, SlotType.MEDIUM),
                free(2, 11, SlotType.MEDIUM)));
        assertEquals("F2-S10", pick(VehicleType.CAR, slots));
    }

    @Test
    void emptyOrNullInputGivesEmptyResult() {
        assertTrue(service.selectBestSlot(v(VehicleType.CAR), List.of()).isEmpty());
        assertTrue(service.selectBestSlot(v(VehicleType.CAR), null).isEmpty());
        assertTrue(service.selectBestSlot(null, List.of(free(1, 9, SlotType.MEDIUM))).isEmpty());
    }
}
