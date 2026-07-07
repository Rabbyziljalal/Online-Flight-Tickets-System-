package com.flightsystem.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flightsystem.dto.FlightItinerary;
import com.flightsystem.dto.FlightSearchResult;
import com.flightsystem.dto.live.AviationSearchResponse;
import com.flightsystem.model.Airport;
import com.flightsystem.model.Flight;
import com.flightsystem.repository.AirportRepository;
import com.flightsystem.repository.FlightRepository;
import com.flightsystem.service.AviationStackFlightService;
import com.flightsystem.service.FlightService;

@RestController
public class ApiController {
    private static final Logger logger = LoggerFactory.getLogger(ApiController.class);

    private final AirportRepository airportRepository;
    private final FlightRepository flightRepository;
    private final FlightService flightService;
    private final AviationStackFlightService aviationStackFlightService;

    public ApiController(AirportRepository airportRepository, FlightRepository flightRepository, FlightService flightService, AviationStackFlightService aviationStackFlightService) {
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
        this.flightService = flightService;
        this.aviationStackFlightService = aviationStackFlightService;
    }

    @GetMapping("/api/flights")
    public FlightPageResponse listFlights(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "10") int limit
    ) {
        int safePage = Math.max(1, page);
        int safeLimit = Math.max(1, Math.min(100, limit));

        List<Flight> allFlights = flightRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        List<Flight> flightsToDisplay = allFlights.size() > 20 ? allFlights.subList(0, 20) : allFlights;

        int totalFlights = flightsToDisplay.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalFlights / (double) safeLimit));
        int fromIndex = Math.min((safePage - 1) * safeLimit, totalFlights);
        int toIndex = Math.min(fromIndex + safeLimit, totalFlights);

        List<FlightListCardDto> data = new ArrayList<>(flightsToDisplay.subList(fromIndex, toIndex)).stream()
            .map(FlightListCardDto::fromFlight)
            .toList();

        PaginationDto pagination = new PaginationDto(
            safePage,
            safeLimit,
            totalFlights,
            totalPages,
            safePage < totalPages,
            safePage > 1
        );

        logger.info("[FlyNova API] /api/flights page={} limit={} returned {} of {} flight(s)", safePage, safeLimit, data.size(), totalFlights);

        return new FlightPageResponse(true, data, pagination);
    }

    @GetMapping("/api/airports")
    public List<AirportDto> searchAirports(@RequestParam(name = "q", required = false) String q) {
        if (q == null || q.trim().length() < 1) {
            logger.info("[FlyNova API] /api/airports called with empty query");
            return List.of();
        }
        String term = q.trim();
        logger.info("[FlyNova API] /api/airports searching for: '{}'", term);

        List<Airport> hits = airportRepository
            .findTop15ByCityIgnoreCaseContainingOrNameIgnoreCaseContainingOrCodeIgnoreCaseContainingOrCountryIgnoreCaseContainingOrderByCityAscCodeAsc(term, term, term, term);

        logger.info("[FlyNova API] /api/airports found {} result(s) for '{}'", hits.size(), term);
        return hits.stream().map(AirportDto::from).collect(Collectors.toList());
    }

    @GetMapping("/api/search/results")
    public SearchResultsResponse searchResults(
        @RequestParam String departureCity,
        @RequestParam String arrivalCity,
        @RequestParam String departureDate,
        @RequestParam(required = false) String sort,
        @RequestParam(defaultValue = "1") int adults,
        @RequestParam(defaultValue = "0") int children,
        @RequestParam(defaultValue = "0") int infants,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) String airlines,
        @RequestParam(required = false) String stops,
        @RequestParam(required = false) String timeSlots
    ) {
        LocalDate date = LocalDate.parse(departureDate);
        FlightSearchResult result = flightService.searchFlights(departureCity, arrivalCity, date, sort);
        int passengers = Math.max(1, adults + children + infants);

        Set<String> airlineFilter = parseSet(airlines);
        Set<String> stopFilter = parseSet(stops);
        Set<String> timeSlotFilter = parseSet(timeSlots);

        List<FlightCardDto> direct = result.getDirectFlights().stream()
            .map(flight -> FlightCardDto.fromFlight(flight, passengers))
            .filter(card -> maxPrice == null || card.price().compareTo(maxPrice) <= 0)
            .filter(card -> airlineFilter.isEmpty() || airlineFilter.contains(card.airline()) || card.legs().stream().anyMatch(l -> airlineFilter.contains(l.airline())))
            .filter(card -> stopFilter.isEmpty() || stopFilter.contains("direct"))
            .filter(card -> timeSlotFilter.isEmpty() || timeSlotFilter.contains(card.departureSlot()))
            .toList();

        List<FlightCardDto> connecting = result.getConnectingFlights().stream()
            .map(it -> FlightCardDto.fromItinerary(it, passengers))
            .filter(card -> maxPrice == null || card.price().compareTo(maxPrice) <= 0)
            .filter(card -> airlineFilter.isEmpty() || airlineFilter.contains(card.airline()) || card.legs().stream().anyMatch(l -> airlineFilter.contains(l.airline())))
            .filter(card -> stopFilter.isEmpty() || stopFilter.contains(stopKey(card.numStops())))
            .filter(card -> timeSlotFilter.isEmpty() || timeSlotFilter.contains(card.departureSlot()))
            .toList();

        return new SearchResultsResponse(direct, connecting);
    }

    private String stopKey(int numStops) {
        return switch (numStops) {
            case 0 -> "direct";
            case 1 -> "one-stop";
            case 2 -> "two-stop";
            default -> "multi-stop";
        };
    }

    @GetMapping("/api/live-flights/search")
    public AviationSearchResponse searchLiveFlights(
        @RequestParam String departureCity,
        @RequestParam String arrivalCity,
        @RequestParam(required = false) String departureAirportCode,
        @RequestParam(required = false) String arrivalAirportCode,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate departureDate,
        @RequestParam(defaultValue = "1") int adults,
        @RequestParam(defaultValue = "0") int children,
        @RequestParam(defaultValue = "0") int infants,
        @RequestParam(required = false, defaultValue = "Economy") String travelClass,
        @RequestParam(required = false) String sort
    ) {
        int passengers = Math.max(1, adults + children + infants);
        return aviationStackFlightService.searchFlights(
            departureCity,
            arrivalCity,
            departureAirportCode,
            arrivalAirportCode,
            departureDate,
            passengers,
            travelClass,
            sort
        );
    }

    private Set<String> parseSet(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        return Set.of(value.split(","));
    }

    public static record FlightPageResponse(boolean success, List<FlightListCardDto> data, PaginationDto pagination) {}

    public static record PaginationDto(
        int currentPage,
        int perPage,
        long totalFlights,
        int totalPages,
        boolean hasNextPage,
        boolean hasPrevPage
    ) {}

    public static record FlightListCardDto(
        String airline,
        String airlineLogo,
        String flightNumber,
        String status,
        String departureTime,
        String departureCode,
        String departureAirport,
        String durationLabel,
        String stopsLabel,
        String arrivalTime,
        String arrivalCode,
        String arrivalAirport,
        BigDecimal price,
        String priceLabel,
        String actionLabel,
        String cabinClass,
        String aircraftType
    ) {
        private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

        public static FlightListCardDto fromFlight(Flight flight) {
            long minutes = java.time.Duration.between(flight.getDepartureTime(), flight.getArrivalTime()).toMinutes();
            BigDecimal price = flight.getPrice();
            return new FlightListCardDto(
                flight.getAirline().getName(),
                airlineLogo(flight.getAirline().getCode(), flight.getAirline().getName()),
                flight.getFlightNumber(),
                flight.getStatus(),
                flight.getDepartureTime().format(TIME),
                flight.getDepartureAirport().getCode(),
                flight.getDepartureAirport().getName(),
                formatDuration(minutes),
                "Non-stop",
                flight.getArrivalTime().format(TIME),
                flight.getArrivalAirport().getCode(),
                flight.getArrivalAirport().getName(),
                price,
                String.format("$%,.2f", price),
                "Select Flight",
                "Economy",
                "Airbus A320"
            );
        }

        private static String airlineLogo(String airlineCode, String airlineName) {
            if (airlineCode != null && !airlineCode.isBlank()) {
                return "https://pics.avs.io/40/40/" + airlineCode.toUpperCase() + ".png";
            }
            String cleaned = airlineName == null ? "FL" : airlineName.replaceAll("[^A-Za-z]", "");
            if (cleaned.isBlank()) {
                cleaned = "FL";
            }
            return "https://dummyimage.com/40x40/1a2a5e/ffffff.png&text=" + cleaned.substring(0, Math.min(2, cleaned.length())).toUpperCase();
        }

        private static String formatDuration(long minutes) {
            long hours = minutes / 60;
            long mins = minutes % 60;
            return hours + "h " + mins + "m";
        }
    }

    public static record AirportDto(Long id, String code, String name, String city, String country) {
        public static AirportDto from(Airport a) {
            return new AirportDto(a.getId(), a.getCode(), a.getName(), a.getCity(), a.getCountry());
        }
    }

    public static record SearchResultsResponse(List<FlightCardDto> directFlights, List<FlightCardDto> connectingFlights) {}

    public static record LegDto(
        Long flightId,
        String airline,
        String airlineCode,
        String flightNumber,
        String departureCode,
        String arrivalCode,
        String departureTime,
        String arrivalTime,
        String durationLabel,
        String aircraftType
    ) {}

    public static record FlightCardDto(
        String kind,
        Long flightId,
        Long primaryFlightId,
        Long secondaryFlightId,
        String airline,
        String logoText,
        String flightNumber,
        String departureCode,
        String arrivalCode,
        String departureAirport,
        String arrivalAirport,
        String departureTime,
        String arrivalTime,
        String durationLabel,
        String stopsLabel,
        String departureSlot,
        BigDecimal price,
        BigDecimal totalPrice,
        String totalPriceLabel,
        String baggageInfo,
        String mealInfo,
        String aircraftType,
        String detailLink,
        String actionLabel,
        String actionClass,
        int numStops,
        List<LegDto> legs,
        List<LayoverDto> layovers
    ) {
        private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

        public static FlightCardDto fromFlight(Flight flight, int passengers) {
            long minutes = java.time.Duration.between(flight.getDepartureTime(), flight.getArrivalTime()).toMinutes();
            BigDecimal perPerson = flight.getPrice();
            BigDecimal total = perPerson.multiply(BigDecimal.valueOf(passengers));
            LegDto leg = new LegDto(
                flight.getId(),
                flight.getAirline().getName(),
                flight.getAirline().getCode(),
                flight.getFlightNumber(),
                flight.getDepartureAirport().getCode(),
                flight.getArrivalAirport().getCode(),
                flight.getDepartureTime().format(TIME),
                flight.getArrivalTime().format(TIME),
                formatDuration(minutes),
                "Airbus A320"
            );
            return new FlightCardDto(
                "direct",
                flight.getId(),
                flight.getId(),
                null,
                flight.getAirline().getName(),
                airlineLogo(flight.getAirline().getName()),
                flight.getFlightNumber(),
                flight.getDepartureAirport().getCode(),
                flight.getArrivalAirport().getCode(),
                flight.getDepartureAirport().getName(),
                flight.getArrivalAirport().getName(),
                flight.getDepartureTime().format(TIME),
                flight.getArrivalTime().format(TIME),
                formatDuration(minutes),
                "Non-Stop",
                slotFor(flight.getDepartureTime().toLocalTime()),
                perPerson,
                total,
                money(total),
                "1 carry-on + 1 personal item",
                "Complimentary snack",
                "Airbus A320",
                "/seats/" + flight.getId(),
                "Select",
                "btn btn-sky-navy select-flight-btn",
                0,
                List.of(leg),
                List.of()
            );
        }

        public static FlightCardDto fromItinerary(FlightItinerary it, int passengers) {
            Flight first = it.getFirstFlight();
            Flight last = it.getLastFlight();
            BigDecimal perPerson = it.getTotalPrice();
            BigDecimal total = perPerson.multiply(BigDecimal.valueOf(passengers));
            int stops = it.getNumberOfStops();

            List<LegDto> legs = it.getFlights().stream().map(f -> {
                long mins = java.time.Duration.between(f.getDepartureTime(), f.getArrivalTime()).toMinutes();
                return new LegDto(
                    f.getId(),
                    f.getAirline().getName(),
                    f.getAirline().getCode(),
                    f.getFlightNumber(),
                    f.getDepartureAirport().getCode(),
                    f.getArrivalAirport().getCode(),
                    f.getDepartureTime().format(TIME),
                    f.getArrivalTime().format(TIME),
                    formatDuration(mins),
                    "Airbus A320"
                );
            }).collect(Collectors.toList());

            List<LayoverDto> layovers = it.getLayovers().stream()
                .map(l -> new LayoverDto(l.getAirportCode(), l.getAirportName(), l.getCity(), l.getCountry(), l.getLabel(), l.getMinutes()))
                .collect(Collectors.toList());

            String kind = stops == 1 ? "one-stop" : "two-stop";
            String airlineLabel = it.getFlights().stream()
                .map(f -> f.getAirline().getName())
                .distinct()
                .collect(Collectors.joining(" + "));
            String flightLabel = it.getFlights().stream()
                .map(Flight::getFlightNumber)
                .collect(Collectors.joining(" / "));

            String stopsLabel;
            if (stops == 0) {
                stopsLabel = "Non-Stop";
            } else {
                String transit = layovers.stream()
                    .map(l -> {
                        String loc = l.airportCode();
                        if (l.city() != null && !l.city().isEmpty()) {
                            loc += ", " + l.city();
                            if (l.country() != null && !l.country().isEmpty()) {
                                loc += ", " + l.country();
                            }
                        } else if (l.airportName() != null && !l.airportName().isEmpty()) {
                            loc += ", " + l.airportName();
                        }
                        return loc;
                    })
                    .collect(Collectors.joining(", "));
                stopsLabel = stops + " Stop" + (stops == 1 ? "" : "s") + " via " + transit;
            }

            String detailLink = "/booking/confirm?itinerary=" + it.getFlights().stream()
                .map(f -> String.valueOf(f.getId()))
                .collect(Collectors.joining(","));

            return new FlightCardDto(
                kind,
                first.getId(),
                first.getId(),
                it.getFlights().size() > 1 ? it.getSecondFlight().getId() : null,
                airlineLabel,
                airlineLogo(first.getAirline().getName()),
                flightLabel,
                first.getDepartureAirport().getCode(),
                last.getArrivalAirport().getCode(),
                first.getDepartureAirport().getName(),
                last.getArrivalAirport().getName(),
                first.getDepartureTime().format(TIME),
                last.getArrivalTime().format(TIME),
                it.getTotalDurationLabel(),
                stopsLabel,
                slotFor(first.getDepartureTime().toLocalTime()),
                perPerson,
                total,
                money(total),
                "2 checked bags allowed",
                "Meal provided",
                "Mixed fleet",
                detailLink,
                "Select",
                "btn btn-sky-navy select-flight-btn",
                stops,
                legs,
                layovers
            );
        }

        private static String airlineLogo(String airline) {
            String cleaned = airline == null ? "SW" : airline.replaceAll("[^A-Za-z]", "");
            if (cleaned.isBlank()) {
                return "SW";
            }
            return cleaned.substring(0, Math.min(2, cleaned.length())).toUpperCase();
        }

        private static String formatDuration(long minutes) {
            long hours = minutes / 60;
            long mins = minutes % 60;
            return hours + "h " + mins + "m";
        }

        private static String money(BigDecimal value) {
            return String.format("$%,.2f", value);
        }

        private static String slotFor(LocalTime time) {
            int hour = time.getHour();
            if (hour < 12) return "morning";
            if (hour < 17) return "afternoon";
            if (hour < 21) return "evening";
            return "night";
        }
    }

    public static record LayoverDto(String airportCode, String airportName, String city, String country, String label, long minutes) {}
}
