package com.flightsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.flightsystem.model.Airport;

@Repository
public interface AirportRepository extends JpaRepository<Airport, Long> {
    Optional<Airport> findByCode(String code);

    List<Airport> findByCityIgnoreCaseOrderByCodeAsc(String city);

    @Query("select distinct a.city from Airport a order by a.city")
    List<String> findDistinctCities();

    List<Airport> findTop15ByCityIgnoreCaseContainingOrNameIgnoreCaseContainingOrCodeIgnoreCaseContainingOrCountryIgnoreCaseContainingOrderByCityAscCodeAsc(
        String city, String name, String code, String country
    );
}
