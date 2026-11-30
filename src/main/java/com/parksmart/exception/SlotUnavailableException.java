package com.parksmart.exception;

/** Thrown when a slot cannot be claimed or changed (taken concurrently, or occupied during a maintenance toggle). */
public class SlotUnavailableException extends ParkingException {
    public SlotUnavailableException(String message) {
        super(message);
    }
}
