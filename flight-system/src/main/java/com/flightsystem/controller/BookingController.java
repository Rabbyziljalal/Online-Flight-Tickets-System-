package com.flightsystem.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.flightsystem.exception.BookingNotFoundException;
import com.flightsystem.exception.InvalidBookingReferenceException;
import com.flightsystem.exception.MissingBookingDataException;
import com.flightsystem.model.Booking;
import com.flightsystem.model.Flight;
import com.flightsystem.model.Seat;
import com.flightsystem.model.User;
import com.flightsystem.service.BookingService;
import com.flightsystem.service.FlightService;
import com.flightsystem.service.SeatService;
import com.flightsystem.service.UserService;

@Controller
@RequestMapping("/booking")
public class BookingController {
    private final BookingService bookingService;
    private final FlightService flightService;
    private final SeatService seatService;
    private final UserService userService;

    public BookingController(
        BookingService bookingService,
        FlightService flightService,
        SeatService seatService,
        UserService userService
    ) {
        this.bookingService = bookingService;
        this.flightService = flightService;
        this.seatService = seatService;
        this.userService = userService;
    }

    @GetMapping("/confirm")
    public String confirm(
        @RequestParam(required = false) Long flightId,
        @RequestParam(required = false) Long seatId,
        @RequestParam(required = false) Long firstFlightId,
        @RequestParam(required = false) Long secondFlightId,
        @RequestParam(required = false) String itinerary,
        @RequestParam(required = false, defaultValue = "Economy") String travelClass,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String firstName,
        @RequestParam(required = false) String lastName,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
        @RequestParam(required = false) String passportNumber,
        @RequestParam(required = false) String nationality,
        @RequestParam(required = false) String email,
        @RequestParam(required = false) String phone,
        Model model
    ) {
        // If a successful booking was already placed (POST -> confirm), just render the confirmation
        Boolean bookingJustConfirmed = (Boolean) model.getAttribute("bookingJustConfirmed");
        if (Boolean.TRUE.equals(bookingJustConfirmed)) {
            model.addAttribute("bookingConfirmed", true);
            return "booking/confirm";
        }

        Long resolvedFlightId = flightId;
        Long resolvedFirstFlightId = firstFlightId;
        Long resolvedSecondFlightId = secondFlightId;
        if (itinerary != null && !itinerary.isBlank()) {
            List<Long> itineraryIds = Arrays.stream(itinerary.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .toList();
            if (itineraryIds.size() >= 2) {
                resolvedFirstFlightId = itineraryIds.get(0);
                resolvedSecondFlightId = itineraryIds.get(1);
            } else if (itineraryIds.size() == 1) {
                resolvedFlightId = itineraryIds.get(0);
            }
        }

        model.addAttribute("title", title);
        model.addAttribute("firstName", firstName);
        model.addAttribute("lastName", lastName);
        model.addAttribute("dateOfBirth", dateOfBirth);
        model.addAttribute("passportNumber", passportNumber);
        model.addAttribute("nationality", nationality);
        model.addAttribute("email", email);
        model.addAttribute("phone", phone);
        model.addAttribute("travelClass", travelClass);

        String bookingSummary;
        if (resolvedFirstFlightId != null && resolvedSecondFlightId != null) {
            Flight first = flightService.getFlight(resolvedFirstFlightId);
            Flight second = flightService.getFlight(resolvedSecondFlightId);
            BigDecimal totalPrice = first.getPrice().add(second.getPrice());
            long layoverMinutes = Duration.between(first.getArrivalTime(), second.getDepartureTime()).toMinutes();

            bookingSummary = first.getDepartureAirport().getCity() + " → " + second.getArrivalAirport().getCity() + " (" + first.getFlightNumber() + " / " + second.getFlightNumber() + ")";
            model.addAttribute("connecting", true);
            model.addAttribute("firstFlight", first);
            model.addAttribute("secondFlight", second);
            model.addAttribute("totalPrice", totalPrice);
            model.addAttribute("layoverMinutes", layoverMinutes);
            model.addAttribute("bookingSummary", bookingSummary);
            if (!model.containsAttribute("bookingConfirmed")) {
                model.addAttribute("bookingConfirmed", false);
            }
            return "booking/confirm";
        }


        if (resolvedFlightId == null) {
            model.addAttribute("error", "Missing flight selection.");
            model.addAttribute("connecting", false);
            if (!model.containsAttribute("bookingConfirmed")) {
                model.addAttribute("bookingConfirmed", false);
            }
            return "booking/confirm";
        }

        Flight flight = flightService.getFlight(resolvedFlightId);
        Map<String, Seat> seatMap = new LinkedHashMap<>();
        List<Seat> seats = seatService.getSeatsForFlight(resolvedFlightId);
        Set<Long> reservedSeatIds = seatService.getReservedSeatIds(resolvedFlightId);
        for (Seat s : seats) {
            seatMap.put(s.getSeatRow() + "-" + s.getSeatColumn(), s);
        }
        bookingSummary = flight.getDepartureAirport().getCity() + " → " + flight.getArrivalAirport().getCity() + " (" + flight.getFlightNumber() + ")";
        model.addAttribute("flight", flight);
        model.addAttribute("seats", seats);
        model.addAttribute("reservedSeatIds", reservedSeatIds);
        model.addAttribute("seatMap", seatMap);
        model.addAttribute("seatColumns", List.of("A", "B", "C", "D", "E", "F"));
        model.addAttribute("selectedSeatId", seatId);
        model.addAttribute("selectedSeatLabel", null);
        model.addAttribute("connecting", false);
        model.addAttribute("bookingSummary", bookingSummary);
        if (!model.containsAttribute("bookingConfirmed")) {
            model.addAttribute("bookingConfirmed", false);
        }
        return "booking/confirm";
    }

    @PostMapping("/confirm")
    public String submitConfirm(
        @RequestParam(required = false) Long flightId,
        @RequestParam(required = false) String seatId,
        @RequestParam(required = false) Long firstFlightId,
        @RequestParam(required = false) Long secondFlightId,
        @RequestParam(required = false, defaultValue = "Economy") String travelClass,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String firstName,
        @RequestParam(required = false) String lastName,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
        @RequestParam(required = false) String passportNumber,
        @RequestParam(required = false) String nationality,
        @RequestParam(required = false) String email,
        @RequestParam(required = false) String phone,
        Principal principal,
        Model model
    ) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("travelClass", travelClass);

        // Parse seatId safely: virtual seat IDs (e.g. "virtual-12A") are not DB seat IDs
        Long parsedSeatId = null;
        if (seatId != null && !seatId.isBlank() && !seatId.startsWith("virtual-")) {
            try {
                parsedSeatId = Long.valueOf(seatId);
            } catch (NumberFormatException ignored) {
                parsedSeatId = null;
            }
        }

        try {
            Booking booking;
            if (firstFlightId != null && secondFlightId != null) {
                booking = bookingService.createConnectingBooking(
                    user, firstFlightId, secondFlightId,
                    title, firstName, lastName, dateOfBirth,
                    passportNumber, nationality, email, phone
                );
            } else {
                booking = bookingService.createDirectBooking(
                    user, flightId, parsedSeatId,
                    title, firstName, lastName, dateOfBirth,
                    passportNumber, nationality, email, phone
                );
            }
            model.addAttribute("bookingConfirmed", true);
            model.addAttribute("bookingJustConfirmed", true);
            model.addAttribute("booking", booking);
            model.addAttribute("confirmationRecipient", email);
            model.addAttribute("confirmationMessage", "Booking confirmation prepared for your itinerary.");
            return confirm(flightId, parsedSeatId, firstFlightId, secondFlightId, null, travelClass, title, firstName, lastName, dateOfBirth, passportNumber, nationality, email, phone, model);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            return confirm(flightId, parsedSeatId, firstFlightId, secondFlightId, null, travelClass, title, firstName, lastName, dateOfBirth, passportNumber, nationality, email, phone, model);
        } catch (Exception ex) {
            // Catch-all for any unexpected errors (NullPointerException, DataAccessException, etc.)
            System.err.println("[BookingController] Unexpected error during booking confirmation: " + ex.getClass().getName() + ": " + ex.getMessage());
            ex.printStackTrace();
            model.addAttribute("error", "An unexpected error occurred while processing your booking. Please try again or contact support.");
            return confirm(flightId, parsedSeatId, firstFlightId, secondFlightId, null, travelClass, title, firstName, lastName, dateOfBirth, passportNumber, nationality, email, phone, model);
        }
    }

    @GetMapping("/checkin")
    public String checkin(
        Authentication authentication,
        Model model,
        @RequestParam(value = "success", required = false) String success,
        @RequestParam(value = "checkedIn", required = false) String checkedIn,
        @RequestParam(value = "message", required = false) String message
    ) {
        addBookingsIfAuthenticated(authentication, model);
        model.addAttribute("success", success != null);
        model.addAttribute("checkedIn", checkedIn != null);
        model.addAttribute("authMessage", message);
        return "booking/checkin";
    }

    @PostMapping("/checkin")
    public String doCheckin(@RequestParam Long bookingId, Authentication authentication, RedirectAttributes redirectAttributes) {
        if (!isSignedIn(authentication)) {
            redirectAttributes.addAttribute("message", "Please sign in to access online check-in.");
            return "redirect:/booking/checkin";
        }

        try {
            User user = userService.getByEmail(authentication.getName());
            bookingService.checkIn(bookingId, user.getId());
            return "redirect:/booking/checkin?checkedIn";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("searchError", ex.getMessage());
            return "redirect:/booking/checkin";
        }
    }

    @PostMapping("/checkin/search")
    public String searchCheckin(
        @RequestParam String bookingReference,
        @RequestParam String lastName,
        Authentication authentication,
        Model model
    ) {
        addBookingsIfAuthenticated(authentication, model);
        model.addAttribute("bookingReference", bookingReference);
        model.addAttribute("lastName", lastName);

        if (bookingReference == null || bookingReference.isBlank() || lastName == null || lastName.isBlank()) {
            model.addAttribute("searchError", "Booking reference and last name are required.");
            return "booking/checkin";
        }

        try {
            bookingService.findBookingForCheckIn(bookingReference, lastName)
                .ifPresentOrElse(
                    booking -> model.addAttribute("searchBooking", booking),
                    () -> model.addAttribute("searchError", "No booking matched that reference and last name.")
                );
        } catch (Exception ex) {
            model.addAttribute("searchError", "An error occurred while searching for your booking. Please try again.");
        }

        return "booking/checkin";
    }

    @GetMapping("/checkin/details")
    public String showCheckinDetails(
        @RequestParam String bookingReference,
        @RequestParam String lastName,
        @RequestParam(value = "checkedIn", required = false) String checkedIn,
        Authentication authentication,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        addBookingsIfAuthenticated(authentication, model);

        if (bookingReference == null || bookingReference.isBlank() || lastName == null || lastName.isBlank()) {
            redirectAttributes.addFlashAttribute("searchError", "Booking reference and last name are required to load your check-in details.");
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        }

        var optionalBooking = bookingService.findBookingForCheckIn(bookingReference, lastName);
        if (optionalBooking.isEmpty()) {
            redirectAttributes.addFlashAttribute("searchError", "No booking matched that reference and last name.");
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        }

        Booking booking = optionalBooking.get();
        if (booking.getPassenger() == null) {
            redirectAttributes.addFlashAttribute("searchError", "We could not load passenger details for this booking. Please contact support.");
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        }

        model.addAttribute("booking", booking);

        Flight mainFlight = null;
        if (!booking.getBookingFlights().isEmpty()) {
            mainFlight = booking.getBookingFlights().get(0).getFlight();
        }
        model.addAttribute("mainFlight", mainFlight);

        String seatNumber = "Auto-assigned";
        if (!booking.getSeatReservations().isEmpty() && booking.getSeatReservations().get(0).getSeat() != null) {
            seatNumber = booking.getSeatReservations().get(0).getSeat().getSeatNumber();
        }
        model.addAttribute("seatNumber", seatNumber);
        model.addAttribute("travelClass", "Economy");
        model.addAttribute("checkedIn", "true".equalsIgnoreCase(checkedIn) || "CHECKED_IN".equalsIgnoreCase(booking.getStatus()));
        model.addAttribute("hasFlightData", mainFlight != null);
        return "booking/checkin-details";
    }

    @PostMapping("/checkin/confirm")
    public String confirmPublicCheckin(
        @RequestParam String bookingReference,
        @RequestParam String lastName,
        Authentication authentication,
        RedirectAttributes redirectAttributes
    ) {
        if (bookingReference == null || bookingReference.isBlank() || lastName == null || lastName.isBlank()) {
            redirectAttributes.addFlashAttribute("searchError", "Booking reference and last name are required to complete check-in.");
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        }

        try {
            bookingService.checkInByReference(bookingReference, lastName);
            redirectAttributes.addAttribute("bookingReference", bookingReference);
            redirectAttributes.addAttribute("lastName", lastName);
            redirectAttributes.addAttribute("checkedIn", "true");
            return "redirect:/booking/checkin/details";
        } catch (BookingNotFoundException ex) {
            redirectAttributes.addFlashAttribute("searchError", ex.getMessage());
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("searchError", ex.getMessage());
            redirectAttributes.addFlashAttribute("bookingReference", bookingReference);
            redirectAttributes.addFlashAttribute("lastName", lastName);
            return "redirect:/booking/checkin";
        }
    }

    private void addBookingsIfAuthenticated(Authentication authentication, Model model) {
        if (!isSignedIn(authentication)) {
            model.addAttribute("bookings", List.of());
            model.addAttribute("signedIn", false);
            return;
        }

        User user = userService.getByEmail(authentication.getName());
        List<Booking> bookings = bookingService.getUserBookings(user.getId());
        model.addAttribute("bookings", bookings);
        model.addAttribute("signedIn", true);
        model.addAttribute("currentUserName", user.getName());
    }

    private boolean isSignedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated() && authentication.getName() != null && !"anonymousUser".equalsIgnoreCase(authentication.getName());
    }
}
