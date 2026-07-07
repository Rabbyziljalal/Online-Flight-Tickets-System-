package com.flightsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flightsystem.model.BookingFlight;

public interface BookingFlightRepository extends JpaRepository<BookingFlight, Long> {
}
