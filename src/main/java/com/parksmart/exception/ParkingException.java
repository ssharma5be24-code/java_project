package com.parksmart.exception;

/**
 * Base class of all <b>business</b> errors (vehicle already parked, facility full, ...).
 * <p>
 * It is a checked exception so that the compiler forces controllers to handle it.
 * Its message is always safe to show to the user; it never contains SQL or stack traces.
 */
public class ParkingException extends Exception {
    public ParkingException(String message) {
        super(message);
    }

    public ParkingException(String message, Throwable cause) {
        super(message, cause);
    }
}
