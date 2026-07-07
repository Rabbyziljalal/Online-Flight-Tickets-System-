package com.flightsystem.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flightsystem.model.Flight;

@Repository
public interface FlightRepository extends JpaRepository<Flight, Long> {
    List<Flight> findByDepartureAirport_IdInAndArrivalAirport_IdInAndDepartureTimeBetween(
        Collection<Long> departureAirportIds,
        Collection<Long> arrivalAirportIds,
        LocalDateTime start,
        LocalDateTime end
    );

    List<Flight> findByDepartureAirport_IdInAndDepartureTimeBetween(
        Collection<Long> departureAirportIds,
        LocalDateTime start,
        LocalDateTime end
    );
}
