package com.flightsystem.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flightsystem.dto.FlightItinerary;
import com.flightsystem.dto.FlightSearchResult;
import com.flightsystem.model.Airport;
import com.flightsystem.model.Flight;
import com.flightsystem.repository.AirportRepository;
import com.flightsystem.repository.FlightRepository;

@Service
public class FlightService {
    private static final Logger logger = LoggerFactory.getLogger(FlightService.class);

    private final FlightRepository flightRepository;
    private final AirportRepository airportRepository;

    public FlightService(FlightRepository flightRepository, AirportRepository airportRepository) {
        this.flightRepository = flightRepository;
        this.airportRepository = airportRepository;
    }

    @Transactional(readOnly = true)
    public List<String> getCities() {
        return airportRepository.findDistinctCities();
    }

    @Transactional(readOnly = true)
    public FlightSearchResult searchFlights(String departureCity, String arrivalCity, LocalDate date, String sort) {
        logger.info("[FlyNova] Flight search requested: departureCity='{}', arrivalCity='{}', date={}, sort={}",
            departureCity, arrivalCity, date, sort);

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<Long> departureAirportIds = resolveAirportIds(departureCity);
        List<Long> arrivalAirportIds = resolveAirportIds(arrivalCity);

        logger.info("[FlyNova] Resolved airport IDs: departure={}, arrival={}", departureAirportIds, arrivalAirportIds);

        if (departureAirportIds.isEmpty()) {
            logger.warn("[FlyNova] No departure airports found for term: {}", departureCity);
            return new FlightSearchResult(List.of(), List.of());
        }
        if (arrivalAirportIds.isEmpty()) {
            logger.warn("[FlyNova] No arrival airports found for term: {}", arrivalCity);
            return new FlightSearchResult(List.of(), List.of());
        }

        // Remove overlap: if departure and arrival share airports, exclude them from each other
        Set<Long> depSet = new LinkedHashSet<>(departureAirportIds);
        Set<Long> arrSet = new LinkedHashSet<>(arrivalAirportIds);

        List<Flight> directFlights = flightRepository
            .findByDepartureAirport_IdInAndArrivalAirport_IdInAndDepartureTimeBetween(
                departureAirportIds,
                arrivalAirportIds,
                start,
                end
            );

        // Enforce realistic direct flight durations: 8-12 hours (480-720 minutes)
        final long MIN_DIRECT_MINUTES = 1 * 60L;
        final long MAX_DIRECT_MINUTES = 20 * 60L;
        directFlights = directFlights.stream()
            .filter(f -> {
                long minutes = Duration.between(f.getDepartureTime(), f.getArrivalTime()).toMinutes();
                return minutes >= MIN_DIRECT_MINUTES && minutes <= MAX_DIRECT_MINUTES;
            })
            .collect(Collectors.toList());

        List<Flight> firstLegs = flightRepository
            .findByDepartureAirport_IdInAndDepartureTimeBetween(departureAirportIds, start, end);

        // Cap first legs to prevent combinatorial explosion
        if (firstLegs.size() > 80) {
            firstLegs = firstLegs.subList(0, 80);
        }

        List<FlightItinerary> itineraries = new ArrayList<>();

        // Ensure airport data is loaded for all first legs before building itineraries
        for (Flight f : firstLegs) {
            if (f.getArrivalAirport() != null) {
                f.getArrivalAirport().getCode();
                f.getArrivalAirport().getName();
                f.getArrivalAirport().getCity();
                f.getArrivalAirport().getCountry();
            }
        }

        // 1-stop connections
        for (Flight first : firstLegs) {
            // Skip if first leg already arrives at destination
            if (arrSet.contains(first.getArrivalAirport().getId())) {
                continue;
            }

            // Expanded layover window to allow realistic 20-27h total connecting durations
            LocalDateTime minDeparture = first.getArrivalTime().plusMinutes(45);
            LocalDateTime maxDeparture = first.getArrivalTime().plusHours(14);

            List<Flight> secondLegs = flightRepository
                .findByDepartureAirport_IdInAndArrivalAirport_IdInAndDepartureTimeBetween(
                    List.of(first.getArrivalAirport().getId()),
                    arrivalAirportIds,
                    minDeparture,
                    maxDeparture
                );

            for (Flight second : secondLegs) {
                List<Flight> legs = List.of(first, second);
                String code = first.getArrivalAirport() != null ? first.getArrivalAirport().getCode() : "???";
                Airport dbAirport = airportRepository.findByCode(code).orElse(null);
                List<FlightItinerary.Layover> layovers = List.of(
                    new FlightItinerary.Layover(
                        code,
                        dbAirport != null ? dbAirport.getName() : "Unknown",
                        dbAirport != null ? dbAirport.getCity() : "",
                        dbAirport != null ? dbAirport.getCountry() : "",
                        Duration.between(first.getArrivalTime(), second.getDepartureTime()).toMinutes()
                    )
                );
                itineraries.add(new FlightItinerary(legs, layovers));
            }
        }

        // 2-stop connections
        for (Flight first : firstLegs) {
            if (arrSet.contains(first.getArrivalAirport().getId())) {
                continue;
            }

            LocalDateTime minDeparture2 = first.getArrivalTime().plusMinutes(45);
            LocalDateTime maxDeparture2 = first.getArrivalTime().plusHours(12);

            // Second leg must NOT arrive at final destination
            List<Flight> secondLegs = flightRepository
                .findByDepartureAirport_IdInAndDepartureTimeBetween(
                    List.of(first.getArrivalAirport().getId()),
                    minDeparture2,
                    maxDeparture2
                );

            // Filter out second legs that already arrive at destination
            List<Flight> viableSecondLegs = secondLegs.stream()
                .filter(f -> !arrSet.contains(f.getArrivalAirport().getId()))
                .limit(15)
                .collect(Collectors.toList());

            for (Flight second : viableSecondLegs) {
                LocalDateTime minDeparture3 = second.getArrivalTime().plusMinutes(45);
                LocalDateTime maxDeparture3 = second.getArrivalTime().plusHours(12);

                List<Flight> thirdLegs = flightRepository
                    .findByDepartureAirport_IdInAndArrivalAirport_IdInAndDepartureTimeBetween(
                        List.of(second.getArrivalAirport().getId()),
                        arrivalAirportIds,
                        minDeparture3,
                        maxDeparture3
                    );

                for (Flight third : thirdLegs) {
                    List<Flight> legs = List.of(first, second, third);
                    String code1 = first.getArrivalAirport() != null ? first.getArrivalAirport().getCode() : "???";
                    String code2 = second.getArrivalAirport() != null ? second.getArrivalAirport().getCode() : "???";
                    Airport db1 = airportRepository.findByCode(code1).orElse(null);
                    Airport db2 = airportRepository.findByCode(code2).orElse(null);
                    List<FlightItinerary.Layover> layovers = new ArrayList<>();
                    layovers.add(new FlightItinerary.Layover(
                        code1,
                        db1 != null ? db1.getName() : "Unknown",
                        db1 != null ? db1.getCity() : "",
                        db1 != null ? db1.getCountry() : "",
                        Duration.between(first.getArrivalTime(), second.getDepartureTime()).toMinutes()
                    ));
                    layovers.add(new FlightItinerary.Layover(
                        code2,
                        db2 != null ? db2.getName() : "Unknown",
                        db2 != null ? db2.getCity() : "",
                        db2 != null ? db2.getCountry() : "",
                        Duration.between(second.getArrivalTime(), third.getDepartureTime()).toMinutes()
                    ));
                    itineraries.add(new FlightItinerary(legs, layovers));
                }
            }
        }

        // Deduplicate itineraries by exact same sequence of flight IDs
        List<FlightItinerary> uniqueItineraries = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (FlightItinerary it : itineraries) {
            String key = it.getFlights().stream()
                .map(f -> String.valueOf(f.getId()))
                .collect(Collectors.joining("-"));
            if (seen.add(key)) {
                uniqueItineraries.add(it);
            }
        }

        // Enforce realistic connecting flight total durations: 12-27 hours (720-1620 minutes)
        final long MIN_CONNECTING_MINUTES = 12 * 60L;
        final long MAX_CONNECTING_MINUTES = 27 * 60L;
        uniqueItineraries = uniqueItineraries.stream()
            .filter(it -> {
                long minutes = it.getTotalDurationMinutes();
                return minutes >= MIN_CONNECTING_MINUTES && minutes <= MAX_CONNECTING_MINUTES;
            })
            .collect(Collectors.toList());

        sortDirectFlights(directFlights, sort);
        sortItineraries(uniqueItineraries, sort);

        logger.info("[FlyNova] Search complete: {} direct, {} connecting (1-stop + 2-stop) itineraries",
            directFlights.size(), uniqueItineraries.size());

        return new FlightSearchResult(directFlights, uniqueItineraries);
    }

    private List<Long> resolveAirportIds(String locationTerm) {
        if (locationTerm == null || locationTerm.isBlank()) {
            logger.warn("[FlyNova] Empty location term provided");
            return List.of();
        }

        String term = locationTerm.trim();
        logger.info("[FlyNova] Resolving airports for term: '{}'", term);

        List<Airport> exactCityMatches = airportRepository.findByCityIgnoreCaseOrderByCodeAsc(term);
        if (!exactCityMatches.isEmpty()) {
            List<Long> ids = exactCityMatches.stream()
                .map(Airport::getId)
                .collect(Collectors.toList());
            logger.info("[FlyNova] Exact city match found for '{}': {} airport(s)", term, ids.size());
            return ids;
        }

        List<Airport> fuzzyMatches = airportRepository
            .findTop15ByCityIgnoreCaseContainingOrNameIgnoreCaseContainingOrCodeIgnoreCaseContainingOrCountryIgnoreCaseContainingOrderByCityAscCodeAsc(term, term, term, term);

        LinkedHashSet<Long> airportIds = fuzzyMatches.stream()
            .map(Airport::getId)
            .collect(Collectors.toCollection(LinkedHashSet::new));

        logger.info("[FlyNova] Fuzzy search for '{}': {} match(es)", term, airportIds.size());
        if (airportIds.isEmpty()) {
            logger.warn("[FlyNova] No airports found for term: '{}'", term);
        }

        return List.copyOf(airportIds);
    }

    private void sortDirectFlights(List<Flight> flights, String sort) {
        Comparator<Flight> comparator = Comparator.comparing(Flight::getPrice);
        if ("fastest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(flight -> Duration.between(flight.getDepartureTime(), flight.getArrivalTime()));
        } else if ("earliest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Flight::getDepartureTime);
        } else if ("cheapest".equalsIgnoreCase(sort) || sort == null || sort.isBlank()) {
            comparator = Comparator.comparing(Flight::getPrice);
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Flight::getPrice).reversed();
        } else if ("arrival_earliest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Flight::getArrivalTime);
        } else if ("latest_departure".equalsIgnoreCase(sort) || "departure_latest".equalsIgnoreCase(sort) || "arrival_latest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Flight::getDepartureTime).reversed();
        }
        flights.sort(comparator);
    }

    private void sortItineraries(List<FlightItinerary> itineraries, String sort) {
        Comparator<FlightItinerary> comparator = Comparator.comparing(FlightItinerary::getTotalPrice);
        if ("fastest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(FlightItinerary::getTotalDurationMinutes);
        } else if ("earliest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(it -> it.getFirstFlight().getDepartureTime());
        } else if ("cheapest".equalsIgnoreCase(sort) || sort == null || sort.isBlank()) {
            comparator = Comparator.comparing(FlightItinerary::getTotalPrice);
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(FlightItinerary::getTotalPrice).reversed();
        } else if ("arrival_earliest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(it -> it.getLastFlight().getArrivalTime());
        } else if ("latest_departure".equalsIgnoreCase(sort) || "departure_latest".equalsIgnoreCase(sort) || "arrival_latest".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing((FlightItinerary it) -> it.getFirstFlight().getDepartureTime()).reversed();
        }
        itineraries.sort(comparator);
    }

    @Transactional(readOnly = true)
    public Flight getFlight(Long flightId) {
        return flightRepository.findById(flightId)
            .orElseThrow(() -> new IllegalArgumentException("Flight not found."));
    }
}
