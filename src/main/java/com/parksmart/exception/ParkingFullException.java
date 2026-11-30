package com.parksmart.exception;

/** Thrown when no slot at all is available in the facility. */
public class ParkingFullException extends ParkingException {
    public ParkingFullException(String message) {
        super(message);
    }
}
