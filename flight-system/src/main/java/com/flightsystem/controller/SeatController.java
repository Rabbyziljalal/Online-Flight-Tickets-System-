package com.flightsystem.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.flightsystem.model.Flight;
import com.flightsystem.model.Seat;
import com.flightsystem.service.FlightService;
import com.flightsystem.service.SeatService;

@Controller
@RequestMapping("/seats")
public class SeatController {
    private final FlightService flightService;
    private final SeatService seatService;

    public SeatController(FlightService flightService, SeatService seatService) {
        this.flightService = flightService;
        this.seatService = seatService;
    }

    @GetMapping("/{flightId}")
    public String seatMap(@PathVariable Long flightId, Model model) {
        Flight flight = flightService.getFlight(flightId);
        List<Seat> seats = seatService.getSeatsForFlight(flightId);
        Set<Long> reservedSeatIds = seatService.getReservedSeatIds(flightId);
        Map<String, Seat> seatMap = new LinkedHashMap<>();
        for (Seat seat : seats) {
            seatMap.put(seat.getSeatRow() + "-" + seat.getSeatColumn(), seat);
        }

        model.addAttribute("flight", flight);
        model.addAttribute("seats", seats);
        model.addAttribute("reservedSeatIds", reservedSeatIds);
        model.addAttribute("seatMap", seatMap);
        model.addAttribute("seatColumns", List.of("A", "B", "C", "D", "E", "F"));
        return "seat/seatmap";
    }
}
