package com.flightsystem.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flightsystem.model.Booking;
import com.flightsystem.model.Flight;
import com.flightsystem.model.User;
import com.flightsystem.repository.BookingRepository;
import com.flightsystem.repository.FlightRepository;
import com.flightsystem.repository.PassengerRepository;
import com.flightsystem.repository.SeatRepository;
import com.flightsystem.repository.SeatReservationRepository;
import com.flightsystem.repository.UserRepository;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final SeatRepository seatRepository;

    public AdminService(
        UserRepository userRepository,
        BookingRepository bookingRepository,
        FlightRepository flightRepository,
        PassengerRepository passengerRepository,
        SeatReservationRepository seatReservationRepository,
        SeatRepository seatRepository
    ) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.seatRepository = seatRepository;
    }

    // ═══ Dashboard Statistics ═══

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalFlights", flightRepository.count());
        stats.put("totalBookings", bookingRepository.count());

        List<Booking> allBookings = bookingRepository.findAll();
        long confirmed = allBookings.stream().filter(b -> "CONFIRMED".equalsIgnoreCase(b.getStatus())).count();
        long cancelled = allBookings.stream().filter(b -> "CANCELLED".equalsIgnoreCase(b.getStatus())).count();
        stats.put("confirmedBookings", confirmed);
        stats.put("cancelledBookings", cancelled);

        BigDecimal totalRevenue = allBookings.stream()
            .filter(b -> "CONFIRMED".equalsIgnoreCase(b.getStatus()))
            .map(Booking::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalRevenue", totalRevenue);

        stats.put("totalCheckins", seatReservationRepository.count());
        stats.put("totalPassengers", passengerRepository.count());
        stats.put("totalSeatReservations", seatReservationRepository.count());

        return stats;
    }

    // ═══ User Management ═══

    @Transactional(readOnly = true)
    public Page<User> getAllUsers(PageRequest pageRequest) {
        return userRepository.findAll(pageRequest);
    }

    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Transactional
    public void updateUserRole(Long userId, String role) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setRole(role);
            userRepository.save(user);
        });
    }

    // ═══ Booking Management ═══

    @Transactional(readOnly = true)
    public Page<Booking> getAllBookings(PageRequest pageRequest) {
        return bookingRepository.findAll(pageRequest);
    }

    @Transactional(readOnly = true)
    public List<Booking> getAllBookingsList() {
        return bookingRepository.findAll(Sort.by(Sort.Direction.DESC, "bookedAt"));
    }

    @Transactional(readOnly = true)
    public Page<Booking> getConfirmedBookings(PageRequest pageRequest) {
        return bookingRepository.findAll(pageRequest);
    }

    @Transactional(readOnly = true)
    public Page<Booking> getCancelledBookings(PageRequest pageRequest) {
        return bookingRepository.findAll(pageRequest);
    }

    @Transactional(readOnly = true)
    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Booking> getBookingByReference(String reference) {
        return bookingRepository.findByBookingReference(reference);
    }

    @Transactional
    public void cancelBooking(Long bookingId) {
        bookingRepository.findById(bookingId).ifPresent(booking -> {
            booking.setStatus("CANCELLED");
            bookingRepository.save(booking);
        });
    }

    @Transactional
    public void deleteBooking(Long bookingId) {
        bookingRepository.deleteById(bookingId);
    }

    @Transactional
    public void restoreBooking(Long bookingId) {
        bookingRepository.findById(bookingId).ifPresent(booking -> {
            booking.setStatus("CONFIRMED");
            bookingRepository.save(booking);
        });
    }

    // ═══ Flight Management ═══

    @Transactional(readOnly = true)
    public Page<Flight> getAllFlights(PageRequest pageRequest) {
        return flightRepository.findAll(pageRequest);
    }

    @Transactional(readOnly = true)
    public List<Flight> getAllFlightsList() {
        return flightRepository.findAll(Sort.by(Sort.Direction.DESC, "departureTime"));
    }

    @Transactional(readOnly = true)
    public Optional<Flight> getFlightById(Long id) {
        return flightRepository.findById(id);
    }

    @Transactional
    public Flight saveFlight(Flight flight) {
        return flightRepository.save(flight);
    }

    @Transactional
    public void deleteFlight(Long id) {
        flightRepository.deleteById(id);
    }
}