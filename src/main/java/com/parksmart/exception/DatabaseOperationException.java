package com.parksmart.exception;

/**
 * Wraps an unexpected {@link java.sql.SQLException} (database down, SQL error, ...).
 * <p>
 * Unchecked on purpose: callers cannot do anything useful to recover, so the exception
 * travels up to the controller, which logs the full detail and shows a generic message.
 */
public class DatabaseOperationException extends RuntimeException {
    public DatabaseOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
