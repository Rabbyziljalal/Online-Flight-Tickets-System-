package com.flightsystem.dto;

public class SeatReserveResponse {
    private String seatNumber;
    private String message;

    public SeatReserveResponse(String seatNumber, String message) {
        this.seatNumber = seatNumber;
        this.message = message;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public String getMessage() {
        return message;
    }
}
