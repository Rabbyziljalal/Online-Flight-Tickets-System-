package com.flightsystem.controller;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.flightsystem.controller.ApiController.FlightListCardDto;
import com.flightsystem.dto.FlightSearchResult;
import com.flightsystem.repository.FlightRepository;
import com.flightsystem.service.FlightService;

@Controller
public class FlightController {
    private final FlightService flightService;
    private final FlightRepository flightRepository;

    public FlightController(FlightService flightService, FlightRepository flightRepository) {
        this.flightService = flightService;
        this.flightRepository = flightRepository;
    }

    @GetMapping("/")
    public String root(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:/search";
        }
        return "redirect:/login";
    }

    @GetMapping("/search")
    public String searchForm(Model model) {
        model.addAttribute("cities", flightService.getCities());
        List<FlightListCardDto> inventoryFlights = flightRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
            .limit(20)
            .map(FlightListCardDto::fromFlight)
            .toList();
        model.addAttribute("inventoryFlights", inventoryFlights);
        return "flight/search";
    }

    @PostMapping("/search")
    public String searchResults(
        @RequestParam String departureCity,
        @RequestParam String arrivalCity,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate departureDate,
        @RequestParam(value = "sort", required = false) String sort,
        @RequestParam(value = "adults", required = false, defaultValue = "1") int adults,
        @RequestParam(value = "children", required = false, defaultValue = "0") int children,
        @RequestParam(value = "infants", required = false, defaultValue = "0") int infants,
        @RequestParam(value = "travelClass", required = false, defaultValue = "Economy") String travelClass,
        @RequestParam(value = "tripType", required = false, defaultValue = "oneway") String tripType,
        @RequestParam(value = "returnDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate,
        @RequestParam(value = "departureAirportCode", required = false) String departureAirportCode,
        @RequestParam(value = "arrivalAirportCode", required = false) String arrivalAirportCode,
        @RequestParam(value = "departureAirportData", required = false) String departureAirportData,
        @RequestParam(value = "arrivalAirportData", required = false) String arrivalAirportData,
        Model model
    ) {
        FlightSearchResult result = flightService.searchFlights(
            departureCity,
            arrivalCity,
            departureDate,
            sort
        );
        model.addAttribute("directFlights", result.getDirectFlights());
        model.addAttribute("connectingFlights", result.getConnectingFlights());
        model.addAttribute("departureCity", departureCity);
        model.addAttribute("arrivalCity", arrivalCity);
        model.addAttribute("departureDate", departureDate);
        model.addAttribute("sort", sort == null ? "cheapest" : sort);
        model.addAttribute("adults", adults);
        model.addAttribute("children", children);
        model.addAttribute("infants", infants);
        model.addAttribute("travelClass", travelClass);
        model.addAttribute("tripType", tripType);
        model.addAttribute("returnDate", returnDate);
        model.addAttribute("departureAirportCode", departureAirportCode);
        model.addAttribute("arrivalAirportCode", arrivalAirportCode);
        model.addAttribute("departureAirportData", departureAirportData);
        model.addAttribute("arrivalAirportData", arrivalAirportData);
        Set<String> airlines = new LinkedHashSet<>();
        result.getDirectFlights().forEach(flight -> airlines.add(flight.getAirline().getName()));
        result.getConnectingFlights().forEach(option -> {
            option.getFlights().forEach(flight -> airlines.add(flight.getAirline().getName()));
        });
        model.addAttribute("airlines", List.copyOf(airlines));
        return "flight/results";
    }
}
