package com.parksmart.exception;

/** Thrown for malformed registration numbers, unknown vehicle types, or a registration already stored with another type. */
public class InvalidVehicleException extends ParkingException {
    public InvalidVehicleException(String message) {
        super(message);
    }
}
