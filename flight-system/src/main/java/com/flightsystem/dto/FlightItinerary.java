package com.flightsystem.dto;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.flightsystem.model.Airport;
import com.flightsystem.model.Flight;

public class FlightItinerary {
    private final List<Flight> flights;
    private final BigDecimal totalPrice;
    private final List<Layover> layovers;

    public FlightItinerary(List<Flight> flights) {
        this(flights, null);
    }

    public FlightItinerary(List<Flight> flights, List<Layover> layovers) {
        this.flights = Collections.unmodifiableList(new ArrayList<>(flights));
        this.totalPrice = flights.stream()
            .map(Flight::getPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.layovers = layovers != null ? layovers : computeLayovers();
    }

    private List<Layover> computeLayovers() {
        List<Layover> layovers = new ArrayList<>();
        for (int i = 0; i < flights.size() - 1; i++) {
            Flight arrival = flights.get(i);
            Flight departure = flights.get(i + 1);
            long minutes = Duration.between(arrival.getArrivalTime(), departure.getDepartureTime()).toMinutes();
            if (arrival.getArrivalAirport() != null) {
                Airport apt = arrival.getArrivalAirport();
                layovers.add(new Layover(
                    apt.getCode(), apt.getName(), apt.getCity(), apt.getCountry(), minutes
                ));
            } else {
                layovers.add(new Layover("???", "Unknown", "", "", minutes));
            }
        }
        return layovers;
    }

    public List<Flight> getFlights() {
        return flights;
    }

    public Flight getFirstFlight() {
        return flights.isEmpty() ? null : flights.get(0);
    }

    public Flight getSecondFlight() {
        return flights.size() > 1 ? flights.get(1) : null;
    }

    public Flight getLastFlight() {
        return flights.isEmpty() ? null : flights.get(flights.size() - 1);
    }

    public int getNumberOfStops() {
        return Math.max(0, flights.size() - 1);
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public long getTotalDurationMinutes() {
        if (flights.isEmpty()) return 0;
        return Duration.between(
            getFirstFlight().getDepartureTime(),
            getLastFlight().getArrivalTime()
        ).toMinutes();
    }

    public String getTotalDurationLabel() {
        long totalMinutes = getTotalDurationMinutes();
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return hours + "h " + minutes + "m";
    }

    public List<Layover> getLayovers() {
        return layovers;
    }

    public static class Layover {
        private final String airportCode;
        private final String airportName;
        private final String city;
        private final String country;
        private final long minutes;

        public Layover(String airportCode, String airportName, String city, String country, long minutes) {
            this.airportCode = airportCode;
            this.airportName = airportName;
            this.city = city;
            this.country = country;
            this.minutes = minutes;
        }

        public String getAirportCode() { return airportCode; }
        public String getAirportName() { return airportName; }
        public String getCity() { return city; }
        public String getCountry() { return country; }
        public long getMinutes() { return minutes; }

        public String getLabel() {
            long hours = minutes / 60;
            long mins = minutes % 60;
            if (hours > 0 && mins > 0) return hours + "h " + mins + "m";
            if (hours > 0) return hours + "h";
            return mins + "m";
        }
    }
}