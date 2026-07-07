package com.flightsystem.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flightsystem.model.Flight;
import com.flightsystem.model.Seat;
import com.flightsystem.repository.SeatRepository;

@Service
public class SeatService {
    private static final Logger logger = LoggerFactory.getLogger(SeatService.class);
    private final SeatRepository seatRepository;

    public SeatService(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<Seat> getSeatsForFlight(Long flightId) {
        return seatRepository.findByFlight_IdOrderBySeatRowAscSeatColumnAsc(flightId);
    }

    @Transactional(readOnly = true)
    public Seat getSeatForFlight(Long flightId, Long seatId) {
        Seat seat = seatRepository.findLockedById(seatId)
            .orElseThrow(() -> new IllegalArgumentException("Seat not found."));
        if (!seat.getFlight().getId().equals(flightId)) {
            throw new IllegalArgumentException("Seat not found.");
        }
        return seat;
    }

    @Transactional(readOnly = true)
    public boolean isSeatReserved(Long seatId) {
        return seatRepository.findById(seatId)
            .map(seat -> !seat.isAvailable())
            .orElse(true);
    }

    @Transactional(readOnly = true)
    public Set<Long> getReservedSeatIds(Long flightId) {
        return seatRepository.findByFlight_IdAndAvailableFalse(flightId).stream()
            .map(Seat::getId)
            .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public Seat getFirstAvailableSeat(Long flightId) {
        return seatRepository.findFirstByFlight_IdAndAvailableTrueOrderBySeatRowAscSeatColumnAsc(flightId)
            .orElseThrow(() -> new IllegalArgumentException("Seat not found."));
    }

    @Transactional
    public List<Seat> getOrCreateSeatsForFlight(Flight flight) {
        if (flight == null || flight.getId() == null) {
            logger.error("[SeatService] Cannot get/create seats: flight or flightId is null");
            throw new IllegalArgumentException("Flight information is missing.");
        }

        Long flightId = flight.getId();
        List<Seat> existingSeats = seatRepository.findByFlight_IdOrderBySeatRowAscSeatColumnAsc(flightId);

        if (existingSeats != null && !existingSeats.isEmpty()) {
            logger.info("[SeatService] Found {} existing seats for flightId={}", existingSeats.size(), flightId);
            return existingSeats;
        }

        logger.info("[SeatService] No seats found for flightId={}. Generating default seat layout...", flightId);
        return generateDefaultSeats(flight);
    }

    private List<Seat> generateDefaultSeats(Flight flight) {
        List<Seat> seats = new ArrayList<>();
        String[] classes = {"Economy", "Economy", "Economy", "Economy", "Economy",
                            "Premium Economy", "Premium Economy", "Premium Economy", "Premium Economy", "Premium Economy",
                            "Business", "Business", "Business", "Business", "Business"};
        String[] columns = {"A", "B", "C", "D", "E", "F"};

        for (int row = 1; row <= 30; row++) {
            String seatClass = classes[row - 1];
            for (String column : columns) {
                Seat seat = new Seat();
                seat.setFlight(flight);
                seat.setSeatRow(row);
                seat.setSeatColumn(column);
                seat.setSeatNumber(row + column);
                seat.setSeatClass(seatClass);
                seat.setAvailable(true);
                seats.add(seat);
            }
        }

        List<Seat> savedSeats = seatRepository.saveAll(seats);
        logger.info("[SeatService] Generated and saved {} seats for flightId={}", savedSeats.size(), flight.getId());
        return savedSeats;
    }
}
