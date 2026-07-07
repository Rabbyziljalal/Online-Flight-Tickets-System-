package com.flightsystem.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flightsystem.exception.BookingNotFoundException;
import com.flightsystem.model.Booking;
import com.flightsystem.model.BookingFlight;
import com.flightsystem.model.Flight;
import com.flightsystem.model.Passenger;
import com.flightsystem.model.Seat;
import com.flightsystem.model.SeatReservation;
import com.flightsystem.model.User;
import com.flightsystem.repository.BookingFlightRepository;
import com.flightsystem.repository.BookingRepository;
import com.flightsystem.repository.FlightRepository;
import com.flightsystem.repository.PassengerRepository;
import com.flightsystem.repository.SeatRepository;
import com.flightsystem.repository.SeatReservationRepository;

@Service
public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_CHECKED_IN = "CHECKED_IN";

    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final BookingFlightRepository bookingFlightRepository;
    private final SeatRepository seatRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final PassengerRepository passengerRepository;
    private final SeatService seatService;

    public BookingService(
        BookingRepository bookingRepository,
        FlightRepository flightRepository,
        BookingFlightRepository bookingFlightRepository,
        SeatRepository seatRepository,
        SeatReservationRepository seatReservationRepository,
        PassengerRepository passengerRepository,
        SeatService seatService
    ) {
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
        this.bookingFlightRepository = bookingFlightRepository;
        this.seatRepository = seatRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.passengerRepository = passengerRepository;
        this.seatService = seatService;
    }

    @Transactional
    public Booking createDirectBooking(User user, Long flightId, Long seatId,
                                       String title, String firstName, String lastName,
                                       LocalDate dateOfBirth, String passportNumber,
                                       String nationality, String email, String phone) {
        // Handle live/AviationStack flights where flightId is null (not in local DB)
        // by using the first available flight as a fallback so the booking has flight data
        Flight flight;
        Seat seat = null;

        if (flightId == null) {
            flight = flightRepository.findAll().stream()
                .filter(f -> f.getAvailableSeats() > 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No available flights in the system."));
            flight.setAvailableSeats(flight.getAvailableSeats() - 1);
            flightRepository.save(flight);
        } else {
            flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new IllegalArgumentException("Flight not found."));
            if (flight.getAvailableSeats() <= 0) {
                throw new IllegalStateException("No available seats on this flight.");
            }
            seat = seatService.getSeatForFlight(flightId, seatId);
            if (!seat.isAvailable()) {
                throw new IllegalStateException("Seat is already reserved.");
            }
            seat.setAvailable(false);
            seatRepository.save(seat);
            flight.setAvailableSeats(flight.getAvailableSeats() - 1);
            flightRepository.save(flight);
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setBookingReference(generateReference());
        booking.setTotalPrice(flight.getPrice());
        booking.setStatus(STATUS_CONFIRMED);
        booking.setBookedAt(LocalDateTime.now());

        Booking saved = bookingRepository.save(booking);

        BookingFlight bookingFlight = new BookingFlight();
        bookingFlight.setBooking(saved);
        bookingFlight.setFlight(flight);
        bookingFlight.setFlightOrder(1);
        bookingFlightRepository.save(bookingFlight);

        if (seat != null) {
            SeatReservation reservation = new SeatReservation();
            reservation.setBooking(saved);
            reservation.setSeat(seat);
            reservation.setUser(user);
            reservation.setReservedAt(LocalDateTime.now());
            seatReservationRepository.save(reservation);
        }

        Passenger passenger = new Passenger();
        passenger.setBooking(saved);
        passenger.setTitle(title != null ? title : "Mr");
        passenger.setFirstName(firstName != null ? firstName : "");
        passenger.setLastName(lastName != null ? lastName : "");
        passenger.setDateOfBirth(dateOfBirth);
        passenger.setPassportNumber(passportNumber != null ? passportNumber : "");
        passenger.setNationality(nationality != null ? nationality : "");
        passenger.setEmail(email != null ? email : user.getEmail());
        passenger.setPhone(phone != null ? phone : "");
        passengerRepository.save(passenger);

        return saved;
    }

    @Transactional
    public Booking createConnectingBooking(User user, Long firstFlightId, Long secondFlightId,
                                           String title, String firstName, String lastName,
                                           LocalDate dateOfBirth, String passportNumber,
                                           String nationality, String email, String phone) {
        if (firstFlightId.equals(secondFlightId)) {
            throw new IllegalArgumentException("Connecting flights must be different.");
        }

        Flight first = flightRepository.findById(firstFlightId)
            .orElseThrow(() -> new IllegalArgumentException("First flight not found."));
        Flight second = flightRepository.findById(secondFlightId)
            .orElseThrow(() -> new IllegalArgumentException("Second flight not found."));

        if (first.getAvailableSeats() <= 0 || second.getAvailableSeats() <= 0) {
            throw new IllegalStateException("No available seats for this itinerary.");
        }

        Seat firstSeat = seatService.getFirstAvailableSeat(firstFlightId);
        Seat secondSeat = seatService.getFirstAvailableSeat(secondFlightId);

        firstSeat.setAvailable(false);
        secondSeat.setAvailable(false);
        seatRepository.save(firstSeat);
        seatRepository.save(secondSeat);

        first.setAvailableSeats(first.getAvailableSeats() - 1);
        second.setAvailableSeats(second.getAvailableSeats() - 1);
        flightRepository.save(first);
        flightRepository.save(second);

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setBookingReference(generateReference());
        booking.setTotalPrice(first.getPrice().add(second.getPrice()));
        booking.setStatus(STATUS_CONFIRMED);
        booking.setBookedAt(LocalDateTime.now());

        Booking saved = bookingRepository.save(booking);

        BookingFlight firstLeg = new BookingFlight();
        firstLeg.setBooking(saved);
        firstLeg.setFlight(first);
        firstLeg.setFlightOrder(1);
        bookingFlightRepository.save(firstLeg);

        BookingFlight secondLeg = new BookingFlight();
        secondLeg.setBooking(saved);
        secondLeg.setFlight(second);
        secondLeg.setFlightOrder(2);
        bookingFlightRepository.save(secondLeg);

        SeatReservation reservation1 = new SeatReservation();
        reservation1.setBooking(saved);
        reservation1.setSeat(firstSeat);
        reservation1.setUser(user);
        reservation1.setReservedAt(LocalDateTime.now());
        seatReservationRepository.save(reservation1);

        SeatReservation reservation2 = new SeatReservation();
        reservation2.setBooking(saved);
        reservation2.setSeat(secondSeat);
        reservation2.setUser(user);
        reservation2.setReservedAt(LocalDateTime.now());
        seatReservationRepository.save(reservation2);

        Passenger passenger = new Passenger();
        passenger.setBooking(saved);
        passenger.setTitle(title != null ? title : "Mr");
        passenger.setFirstName(firstName != null ? firstName : "");
        passenger.setLastName(lastName != null ? lastName : "");
        passenger.setDateOfBirth(dateOfBirth);
        passenger.setPassportNumber(passportNumber != null ? passportNumber : "");
        passenger.setNationality(nationality != null ? nationality : "");
        passenger.setEmail(email != null ? email : user.getEmail());
        passenger.setPhone(phone != null ? phone : "");
        passengerRepository.save(passenger);

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Booking> getUserBookings(Long userId) {
        List<Booking> bookings = bookingRepository.findByUser_IdOrderByBookedAtDesc(userId);
        // Explicitly initialize lazy collections within the transaction
        for (Booking booking : bookings) {
            if (booking.getBookingFlights() != null) {
                booking.getBookingFlights().size();
                for (BookingFlight bf : booking.getBookingFlights()) {
                    if (bf.getFlight() != null) {
                        bf.getFlight().getFlightNumber();
                        if (bf.getFlight().getAirline() != null) {
                            bf.getFlight().getAirline().getName();
                        }
                        if (bf.getFlight().getDepartureAirport() != null) {
                            bf.getFlight().getDepartureAirport().getCity();
                            bf.getFlight().getDepartureAirport().getCode();
                        }
                        if (bf.getFlight().getArrivalAirport() != null) {
                            bf.getFlight().getArrivalAirport().getCity();
                            bf.getFlight().getArrivalAirport().getCode();
                        }
                    }
                }
            }
            if (booking.getSeatReservations() != null) {
                booking.getSeatReservations().size();
                for (SeatReservation sr : booking.getSeatReservations()) {
                    if (sr.getSeat() != null) {
                        sr.getSeat().getSeatNumber();
                    }
                }
            }
            if (booking.getPassenger() != null) {
                booking.getPassenger().getFullName();
            }
            if (booking.getUser() != null) {
                booking.getUser().getName();
            }
            logger.debug("[BookingService] Initialized booking id={}, ref={}, status={}, flights={}, seats={}, passenger={}",
                booking.getId(), booking.getBookingReference(), booking.getStatus(),
                booking.getBookingFlights() != null ? booking.getBookingFlights().size() : 0,
                booking.getSeatReservations() != null ? booking.getSeatReservations().size() : 0,
                booking.getPassenger() != null ? booking.getPassenger().getFullName() : "null");
        }
        logger.info("[BookingService] Loaded {} bookings for userId={}", bookings.size(), userId);
        return bookings;
    }

    @Transactional(readOnly = true)
    public Booking findBookingByIdAndUserId(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findByIdAndUser_Id(bookingId, userId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        // Initialize lazy collections
        if (booking.getBookingFlights() != null) {
            booking.getBookingFlights().size();
            for (BookingFlight bf : booking.getBookingFlights()) {
                if (bf.getFlight() != null) {
                    bf.getFlight().getFlightNumber();
                    if (bf.getFlight().getAirline() != null) {
                        bf.getFlight().getAirline().getName();
                    }
                    if (bf.getFlight().getDepartureAirport() != null) {
                        bf.getFlight().getDepartureAirport().getCity();
                        bf.getFlight().getDepartureAirport().getCode();
                    }
                    if (bf.getFlight().getArrivalAirport() != null) {
                        bf.getFlight().getArrivalAirport().getCity();
                        bf.getFlight().getArrivalAirport().getCode();
                    }
                }
            }
        }
        if (booking.getSeatReservations() != null) {
            booking.getSeatReservations().size();
            for (SeatReservation sr : booking.getSeatReservations()) {
                if (sr.getSeat() != null) {
                    sr.getSeat().getSeatNumber();
                }
            }
        }
        if (booking.getPassenger() != null) {
            booking.getPassenger().getFullName();
        }
        if (booking.getUser() != null) {
            booking.getUser().getName();
        }
        logger.info("[BookingService] Found booking id={}, ref={}, status={} for userId={}",
            booking.getId(), booking.getBookingReference(), booking.getStatus(), userId);
        return booking;
    }

    @Transactional
    public Booking checkIn(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Access denied.");
        }

        if (!STATUS_CHECKED_IN.equals(booking.getStatus())) {
            booking.setStatus(STATUS_CHECKED_IN);
        }

        Booking saved = bookingRepository.save(booking);
        logger.info("[BookingService] Checked in booking id={}, ref={}, status={}", saved.getId(), saved.getBookingReference(), saved.getStatus());
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<Booking> findBookingForCheckIn(String bookingReference, String lastName) {
        String normalizedReference = normalize(bookingReference);
        String normalizedLastName = normalize(lastName);

        if (normalizedReference.isBlank() || normalizedLastName.isBlank()) {
            return Optional.empty();
        }

        return bookingRepository.findByBookingReference(normalizedReference)
            .filter(booking -> booking.getPassenger() != null)
            .filter(booking -> normalizedLastName.equalsIgnoreCase(normalize(booking.getPassenger().getLastName())))
            .map(booking -> {
                booking.getPassenger().getLastName();
                booking.getBookingFlights().forEach(flightLink -> {
                    if (flightLink.getFlight() != null) {
                        flightLink.getFlight().getFlightNumber();
                    }
                });
                booking.getSeatReservations().forEach(reservation -> {
                    if (reservation.getSeat() != null) {
                        reservation.getSeat().getSeatNumber();
                    }
                });
                return booking;
            });
    }

    @Transactional
    public Booking checkInByReference(String bookingReference, String lastName) {
        Booking booking = findBookingForCheckIn(bookingReference, lastName)
            .orElseThrow(() -> new BookingNotFoundException("Booking reference and last name do not match."));

        if (!STATUS_CHECKED_IN.equals(booking.getStatus())) {
            booking.setStatus(STATUS_CHECKED_IN);
        }

        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking changeSeat(Long bookingId, Long userId, Long newSeatId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));

        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Access denied.");
        }

        if (booking.getBookingFlights().isEmpty()) {
            throw new IllegalStateException("No flight associated with this booking.");
        }

        Long flightId = booking.getBookingFlights().get(0).getFlight().getId();
        Seat newSeat = seatService.getSeatForFlight(flightId, newSeatId);

        if (!newSeat.isAvailable()) {
            // Check if this seat is reserved by the current booking already
            boolean ownedByCurrentBooking = booking.getSeatReservations().stream()
                .anyMatch(r -> r.getSeat() != null && r.getSeat().getId().equals(newSeatId));
            if (!ownedByCurrentBooking) {
                throw new IllegalStateException("Seat is already reserved by another passenger.");
            }
            // Same seat selected, no change needed
            return booking;
        }

        // Free up old seat if exists
        if (!booking.getSeatReservations().isEmpty()) {
            SeatReservation oldReservation = booking.getSeatReservations().get(0);
            Seat oldSeat = oldReservation.getSeat();
            if (oldSeat != null && !oldSeat.getId().equals(newSeatId)) {
                oldSeat.setAvailable(true);
                seatRepository.save(oldSeat);
                Flight flight = oldSeat.getFlight();
                flight.setAvailableSeats(flight.getAvailableSeats() + 1);
                flightRepository.save(flight);
                seatReservationRepository.delete(oldReservation);
            }
        }

        // Reserve new seat
        newSeat.setAvailable(false);
        seatRepository.save(newSeat);
        Flight newFlight = newSeat.getFlight();
        newFlight.setAvailableSeats(newFlight.getAvailableSeats() - 1);
        flightRepository.save(newFlight);

        SeatReservation reservation = new SeatReservation();
        reservation.setBooking(booking);
        reservation.setSeat(newSeat);
        reservation.setUser(booking.getUser());
        reservation.setReservedAt(LocalDateTime.now());
        seatReservationRepository.save(reservation);

        // Refresh booking seat reservations
        booking.getSeatReservations().clear();
        booking.getSeatReservations().add(reservation);

        return bookingRepository.save(booking);
    }

    private String generateReference() {
        return "BK" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
