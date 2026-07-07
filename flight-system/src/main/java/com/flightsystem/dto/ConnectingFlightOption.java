package com.flightsystem.dto;

import java.math.BigDecimal;
import java.time.Duration;

import com.flightsystem.model.Flight;

public class ConnectingFlightOption {
    private final Flight firstFlight;
    private final Flight secondFlight;
    private final BigDecimal totalPrice;
    private final long layoverMinutes;

    public ConnectingFlightOption(Flight firstFlight, Flight secondFlight, BigDecimal totalPrice) {
        this.firstFlight = firstFlight;
        this.secondFlight = secondFlight;
        this.totalPrice = totalPrice;
        this.layoverMinutes = Duration.between(firstFlight.getArrivalTime(), secondFlight.getDepartureTime()).toMinutes();
    }

    public Flight getFirstFlight() {
        return firstFlight;
    }

    public Flight getSecondFlight() {
        return secondFlight;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public long getLayoverMinutes() {
        return layoverMinutes;
    }

    public String getLayoverLabel() {
        long hours = layoverMinutes / 60;
        long minutes = layoverMinutes % 60;
        return hours + "h " + minutes + "m";
    }

    public String getTotalDurationLabel() {
        long totalMinutes = Duration.between(firstFlight.getDepartureTime(), secondFlight.getArrivalTime()).toMinutes();
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return hours + "h " + minutes + "m";
    }
}
