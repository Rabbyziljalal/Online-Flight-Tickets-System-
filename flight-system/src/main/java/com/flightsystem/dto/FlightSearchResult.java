package com.flightsystem.dto;

import java.util.List;

import com.flightsystem.model.Flight;

public class FlightSearchResult {
    private final List<Flight> directFlights;
    private final List<FlightItinerary> connectingItineraries;

    public FlightSearchResult(List<Flight> directFlights, List<FlightItinerary> connectingItineraries) {
        this.directFlights = directFlights;
        this.connectingItineraries = connectingItineraries;
    }

    public List<Flight> getDirectFlights() {
        return directFlights;
    }

    public List<FlightItinerary> getConnectingItineraries() {
        return connectingItineraries;
    }

    public List<FlightItinerary> getConnectingFlights() {
        return connectingItineraries;
    }
}
