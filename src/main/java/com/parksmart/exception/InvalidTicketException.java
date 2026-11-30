package com.parksmart.exception;

/** Thrown when a ticket cannot be found, or is not ACTIVE (already checked out). */
public class InvalidTicketException extends ParkingException {
    public InvalidTicketException(String message) {
        super(message);
    }
}
