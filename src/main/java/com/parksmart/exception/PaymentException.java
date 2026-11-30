package com.parksmart.exception;

/** Thrown when payment details are invalid (insufficient cash, malformed UPI reference, ...). */
public class PaymentException extends ParkingException {
    public PaymentException(String message) {
        super(message);
    }
}
