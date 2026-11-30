package com.parksmart.exception;

/** Thrown when a vehicle that already has an ACTIVE ticket tries to enter again. */
public class DuplicateVehicleException extends ParkingException {
    public DuplicateVehicleException(String message) {
        super(message);
    }
}
