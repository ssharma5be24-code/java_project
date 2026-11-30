package com.parksmart.model;

import com.parksmart.enums.SlotType;
import com.parksmart.enums.VehicleType;
import com.parksmart.exception.InvalidVehicleException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Factory + polymorphism: the same Vehicle reference behaves differently per subclass. */
class VehicleFactoryTest {

    @Test
    void factoryCreatesCorrectSubclass() {
        assertInstanceOf(Bike.class, VehicleFactory.create(VehicleType.BIKE, "PB10AB1234", null));
        assertInstanceOf(Car.class, VehicleFactory.create(VehicleType.CAR, "PB10AB1234", null));
        assertInstanceOf(Truck.class, VehicleFactory.create(VehicleType.TRUCK, "PB10AB1234", null));
    }

    @Test
    void polymorphicCompatibleSlotTypes() {
        Vehicle[] vehicles = {
                VehicleFactory.create(VehicleType.BIKE, "PB10AB1234", null),
                VehicleFactory.create(VehicleType.CAR, "PB10AB1235", null),
                VehicleFactory.create(VehicleType.TRUCK, "PB10AB1236", null)};
        assertEquals(List.of(SlotType.SMALL, SlotType.MEDIUM, SlotType.LARGE), vehicles[0].getCompatibleSlotTypes());
        assertEquals(List.of(SlotType.MEDIUM, SlotType.LARGE), vehicles[1].getCompatibleSlotTypes());
        assertEquals(List.of(SlotType.LARGE), vehicles[2].getCompatibleSlotTypes());
        for (Vehicle v : vehicles) {
            assertTrue(v.canParkIn(SlotType.LARGE), v + " fits LARGE");
        }
        assertFalse(vehicles[1].canParkIn(SlotType.SMALL));
        assertFalse(vehicles[2].canParkIn(SlotType.MEDIUM));
    }

    @Test
    void compatibleListIsImmutable() {
        Vehicle car = VehicleFactory.create(VehicleType.CAR, "PB10AB1234", null);
        assertThrows(UnsupportedOperationException.class, () -> car.getCompatibleSlotTypes().add(SlotType.SMALL));
    }

    @Test
    void vehicleTypeFromString() throws Exception {
        assertEquals(VehicleType.CAR, VehicleType.fromString(" car "));
        assertThrows(InvalidVehicleException.class, () -> VehicleType.fromString("BUS"));
        assertThrows(InvalidVehicleException.class, () -> VehicleType.fromString(""));
        assertThrows(InvalidVehicleException.class, () -> VehicleType.fromString(null));
    }

    @Test
    void floorCountsAndOccupancy() {
        ParkingFloor f = new ParkingFloor(1, 1, "Ground Floor");
        f.addSlot(new ParkingSlot(1, "F1-S01", 1, 1, "Ground Floor", 1, SlotType.SMALL, com.parksmart.enums.SlotStatus.OCCUPIED));
        f.addSlot(new ParkingSlot(2, "F1-S02", 1, 1, "Ground Floor", 2, SlotType.SMALL, com.parksmart.enums.SlotStatus.AVAILABLE));
        f.addSlot(new ParkingSlot(3, "F1-S03", 1, 1, "Ground Floor", 3, SlotType.SMALL, com.parksmart.enums.SlotStatus.MAINTENANCE));
        f.addSlot(new ParkingSlot(4, "F1-S04", 1, 1, "Ground Floor", 4, SlotType.SMALL, com.parksmart.enums.SlotStatus.AVAILABLE));
        assertEquals(1, f.occupiedCount());
        assertEquals(2, f.availableCount());
        assertEquals(1, f.maintenanceCount());
        assertEquals(25.0, f.occupancyPercent());
        assertThrows(IllegalArgumentException.class, () -> f.addSlot(
                new ParkingSlot(5, "F2-S01", 2, 2, "First Floor", 1, SlotType.SMALL, com.parksmart.enums.SlotStatus.AVAILABLE)));
    }
}
