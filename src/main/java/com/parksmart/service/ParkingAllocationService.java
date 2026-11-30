package com.parksmart.service;

import com.parksmart.enums.SlotType;
import com.parksmart.model.ParkingSlot;
import com.parksmart.model.Vehicle;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The slot allocation algorithm ("best fit, lowest floor first").
 * <p>
 * Pure logic, no database access, so it can be unit-tested in isolation.
 * Among the candidate slots it keeps only those that are AVAILABLE and compatible with
 * the vehicle, then picks the minimum according to:
 * <ol>
 *   <li>rank of the slot size in the vehicle's preference list (smallest fitting size first,
 *       so large slots stay free for trucks),</li>
 *   <li>lowest floor number (closest to the entrance),</li>
 *   <li>lowest slot number on that floor.</li>
 * </ol>
 * The stream's {@code min} makes a single pass: O(n) time, O(1) extra space for n slots.
 */
public class ParkingAllocationService {

    public Optional<ParkingSlot> selectBestSlot(Vehicle vehicle, List<ParkingSlot> available) {
        if (vehicle == null || available == null || available.isEmpty()) {
            return Optional.empty();
        }
        List<SlotType> preference = vehicle.getCompatibleSlotTypes();

        Comparator<ParkingSlot> bestFit = Comparator
                .comparingInt((ParkingSlot s) -> preference.indexOf(s.getSlotType()))
                .thenComparingInt(ParkingSlot::getFloorNumber)
                .thenComparingInt(ParkingSlot::getSlotNumber);

        return available.stream()
                .filter(s -> s != null && s.isAvailable())          // never OCCUPIED / MAINTENANCE
                .filter(s -> vehicle.canParkIn(s.getSlotType()))    // never an incompatible size
                .min(bestFit);
    }
}
