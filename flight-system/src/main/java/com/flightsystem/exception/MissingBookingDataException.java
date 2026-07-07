package com.flightsystem.exception;

public class MissingBookingDataException extends RuntimeException {
    public MissingBookingDataException(String message) {
        super(message);
    }

    public MissingBookingDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
