package com.parksmart.exception;

/** Thrown when slots are free, but none fits the vehicle type (e.g. only SMALL slots left for a truck). */
public class NoCompatibleSlotException extends ParkingException {
    public NoCompatibleSlotException(String message) {
        super(message);
    }
}
