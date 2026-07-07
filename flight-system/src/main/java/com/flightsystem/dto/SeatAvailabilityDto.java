package com.flightsystem.dto;

import com.flightsystem.model.Seat;

public class SeatAvailabilityDto {
    private Long id;
    private String seatNumber;
    private int seatRow;
    private String seatColumn;
    private String seatClass;
    private boolean available;

    public SeatAvailabilityDto() {
    }

    public SeatAvailabilityDto(Seat seat) {
        this.id = seat.getId();
        this.seatNumber = seat.getSeatNumber();
        this.seatRow = seat.getSeatRow();
        this.seatColumn = seat.getSeatColumn();
        this.seatClass = seat.getSeatClass();
        this.available = seat.isAvailable();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public int getSeatRow() {
        return seatRow;
    }

    public void setSeatRow(int seatRow) {
        this.seatRow = seatRow;
    }

    public String getSeatColumn() {
        return seatColumn;
    }

    public void setSeatColumn(String seatColumn) {
        this.seatColumn = seatColumn;
    }

    public String getSeatClass() {
        return seatClass;
    }

    public void setSeatClass(String seatClass) {
        this.seatClass = seatClass;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
