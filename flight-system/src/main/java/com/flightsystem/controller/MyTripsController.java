package com.flightsystem.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.flightsystem.model.Booking;
import com.flightsystem.model.Flight;
import com.flightsystem.model.Seat;
import com.flightsystem.model.User;
import com.flightsystem.service.BoardingPassService;
import com.flightsystem.service.BookingService;
import com.flightsystem.service.SeatService;
import com.flightsystem.service.UserService;

@Controller
@RequestMapping("/my-trips")
public class MyTripsController {

    private static final Logger logger = LoggerFactory.getLogger(MyTripsController.class);

    private final BookingService bookingService;
    private final SeatService seatService;
    private final UserService userService;
    private final BoardingPassService boardingPassService;

    public MyTripsController(BookingService bookingService, SeatService seatService, UserService userService, BoardingPassService boardingPassService) {
        this.bookingService = bookingService;
        this.seatService = seatService;
        this.userService = userService;
        this.boardingPassService = boardingPassService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String myTrips(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            return "redirect:/login";
        }
        logger.info("[MyTrips] Loading trips for user: {}", authentication.getName());
        User user = userService.getByEmail(authentication.getName());
        List<Booking> bookings = bookingService.getUserBookings(user.getId());
        logger.info("[MyTrips] Found {} bookings for user {}", bookings.size(), authentication.getName());
        for (Booking b : bookings) {
            logger.info("[MyTrips] Booking id={}, ref={}, status='{}', flights={}, seats={}",
                b.getId(), b.getBookingReference(), b.getStatus(),
                b.getBookingFlights() != null ? b.getBookingFlights().size() : "null",
                b.getSeatReservations() != null ? b.getSeatReservations().size() : "null");
            System.out.println("[DEBUG] Booking ID: " + b.getId() +
                " Status: " + b.getStatus() +
                " Seats: " + (b.getSeatReservations() != null ? b.getSeatReservations().size() : "null"));
        }
        model.addAttribute("bookings", bookings);
        model.addAttribute("currentUserName", user.getName());
        return "booking/my-trips";
    }

    @GetMapping("/seat/{bookingId}")
    @Transactional(readOnly = true)
    public String seatSelection(@PathVariable Long bookingId, Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        logger.info("[MyTrips] Seat selection requested for bookingId={}", bookingId);

        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            logger.warn("[MyTrips] Unauthenticated access attempt for bookingId={}", bookingId);
            return "redirect:/login";
        }

        User user = userService.getByEmail(authentication.getName());
        logger.info("[MyTrips] Authenticated user: userId={}, email={}", user.getId(), user.getEmail());

        if (bookingId == null) {
            logger.error("[MyTrips] bookingId is null");
            redirectAttributes.addFlashAttribute("error", "Invalid booking ID.");
            return "redirect:/my-trips";
        }

        Booking booking;
        try {
            booking = bookingService.findBookingByIdAndUserId(bookingId, user.getId());
        } catch (Exception ex) {
            logger.error("[MyTrips] Error fetching booking bookingId={} for userId={}: {}", bookingId, user.getId(), ex.getMessage(), ex);
            redirectAttributes.addFlashAttribute("error", "Booking not found.");
            return "redirect:/my-trips";
        }

        if (booking == null) {
            logger.warn("[MyTrips] Booking not found: bookingId={}, userId={}", bookingId, user.getId());
            redirectAttributes.addFlashAttribute("error", "Booking not found.");
            return "redirect:/my-trips";
        }

        logger.info("[MyTrips] Booking found: bookingRef={}, status='{}'", booking.getBookingReference(), booking.getStatus());

        Flight flight = null;
        Long flightId = null;
        if (booking.getBookingFlights() != null && !booking.getBookingFlights().isEmpty()) {
            flight = booking.getBookingFlights().get(0).getFlight();
            if (flight != null) {
                flightId = flight.getId();
                logger.info("[MyTrips] Flight resolved: flightId={}, flightNumber={}", flightId, flight.getFlightNumber());
            } else {
                logger.warn("[MyTrips] Flight is null for bookingId={}", bookingId);
            }
        } else {
            logger.warn("[MyTrips] No booking flights for bookingId={}", bookingId);
        }

        if (!"CHECKED_IN".equalsIgnoreCase(booking.getStatus())) {
            logger.warn("[MyTrips] Booking not checked in: bookingId={}, status='{}'", bookingId, booking.getStatus());
            redirectAttributes.addFlashAttribute("error", "Please check in before selecting a seat.");
            return "redirect:/my-trips";
        }

        // If no flight associated with booking, show seat selection page with empty data
        if (flight == null || flightId == null) {
            logger.warn("[MyTrips] No flight data for bookingId={}, showing seat selection page without seat map", bookingId);
            model.addAttribute("booking", booking);
            model.addAttribute("flight", null);
            model.addAttribute("seats", List.of());
            model.addAttribute("reservedSeatIds", Set.of());
            model.addAttribute("seatMap", Map.of());
            model.addAttribute("seatColumns", List.of("A", "B", "C", "D", "E", "F"));
            model.addAttribute("currentSeatId", null);
            model.addAttribute("currentSeatLabel", null);
            model.addAttribute("noFlightMessage", "No flight information is available for this booking. Seat selection will be available once flight details are loaded.");
            return "booking/seat-selection";
        }

        // Ensure seats exist for this flight; auto-generate if missing
        List<Seat> seats;
        try {
            seats = seatService.getOrCreateSeatsForFlight(flight);
        } catch (Exception ex) {
            logger.error("[MyTrips] Failed to load/create seats for flightId={}: {}", flightId, ex.getMessage(), ex);
            redirectAttributes.addFlashAttribute("error", "Seat information is unavailable for this flight.");
            return "redirect:/my-trips";
        }

        if (seats == null || seats.isEmpty()) {
            logger.error("[MyTrips] Seat list is empty after getOrCreateSeatsForFlight for flightId={}", flightId);
            redirectAttributes.addFlashAttribute("error", "Unable to load seat selection. Please try again.");
            return "redirect:/my-trips";
        }

        Set<Long> reservedSeatIds;
        try {
            reservedSeatIds = seatService.getReservedSeatIds(flightId);
        } catch (Exception ex) {
            logger.error("[MyTrips] Failed to get reserved seat IDs for flightId={}: {}", flightId, ex.getMessage(), ex);
            reservedSeatIds = Set.of();
        }

        Map<String, Seat> seatMap = new java.util.LinkedHashMap<>();
        for (Seat s : seats) {
            seatMap.put(s.getSeatRow() + "-" + s.getSeatColumn(), s);
        }

        Long currentSeatId = null;
        String currentSeatLabel = null;
        if (booking.getSeatReservations() != null && !booking.getSeatReservations().isEmpty()) {
            Seat currentSeat = booking.getSeatReservations().get(0).getSeat();
            if (currentSeat != null) {
                currentSeatId = currentSeat.getId();
                currentSeatLabel = currentSeat.getSeatNumber();
            }
        }

        model.addAttribute("booking", booking);
        model.addAttribute("flight", flight);
        model.addAttribute("seats", seats);
        model.addAttribute("reservedSeatIds", reservedSeatIds);
        model.addAttribute("seatMap", seatMap);
        model.addAttribute("seatColumns", List.of("A", "B", "C", "D", "E", "F"));
        model.addAttribute("currentSeatId", currentSeatId);
        model.addAttribute("currentSeatLabel", currentSeatLabel);

        logger.info("[MyTrips] Seat selection page prepared successfully: bookingId={}, flightId={}, seatCount={}, currentSeat={}",
            bookingId, flightId, seats.size(), currentSeatLabel);
        return "booking/seat-selection";
    }

    @PostMapping("/seat/{bookingId}")
    public String selectSeat(@PathVariable Long bookingId, @RequestParam Long seatId, Authentication authentication, RedirectAttributes redirectAttributes) {
        logger.info("[MyTrips] Seat selection POST: bookingId={}, seatId={}", bookingId, seatId);

        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            return "redirect:/login";
        }
        User user = userService.getByEmail(authentication.getName());
        try {
            bookingService.changeSeat(bookingId, user.getId(), seatId);
            redirectAttributes.addFlashAttribute("success", "Seat updated successfully.");
            logger.info("[MyTrips] Seat changed successfully: bookingId={}, seatId={}", bookingId, seatId);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            logger.warn("[MyTrips] Seat change failed: bookingId={}, seatId={}, reason={}", bookingId, seatId, ex.getMessage());
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        } catch (Exception ex) {
            logger.error("[MyTrips] Unexpected error during seat change: bookingId={}, seatId={}", bookingId, seatId, ex);
            redirectAttributes.addFlashAttribute("error", "Unable to update seat. Please try again.");
        }
        return "redirect:/my-trips";
    }

    @GetMapping("/api/seats/{flightId}")
    @ResponseBody
    public ResponseEntity<Set<Long>> getReservedSeats(@PathVariable Long flightId) {
        try {
            return ResponseEntity.ok(seatService.getReservedSeatIds(flightId));
        } catch (Exception ex) {
            logger.error("[MyTrips] API error getting reserved seats for flightId={}: {}", flightId, ex.getMessage(), ex);
            return ResponseEntity.ok(Set.of());
        }
    }

    @GetMapping("/boarding-pass/{bookingId}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> downloadBoardingPass(@PathVariable Long bookingId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equalsIgnoreCase(authentication.getName())) {
            return ResponseEntity.status(401).build();
        }
        User user = userService.getByEmail(authentication.getName());
        try {
            Booking booking = bookingService.findBookingByIdAndUserId(bookingId, user.getId());
            byte[] pdf = boardingPassService.generateBoardingPass(booking);
            String filename = "boarding-pass-" + booking.getBookingReference() + ".pdf";
            return ResponseEntity.ok()
                .header("Content-Type", "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .body(pdf);
        } catch (Exception ex) {
            logger.error("[MyTrips] Failed to generate boarding pass for bookingId={}: {}", bookingId, ex.getMessage(), ex);
            return ResponseEntity.status(500).build();
        }
    }
}
