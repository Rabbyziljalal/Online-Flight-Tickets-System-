package com.flightsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flightsystem.model.Airline;

@Repository
public interface AirlineRepository extends JpaRepository<Airline, Long> {
}
