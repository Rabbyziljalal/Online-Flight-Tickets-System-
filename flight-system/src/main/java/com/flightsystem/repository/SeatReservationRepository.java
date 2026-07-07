package com.flightsystem.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flightsystem.model.SeatReservation;

@Repository
public interface SeatReservationRepository extends JpaRepository<SeatReservation, Long> {
    boolean existsBySeat_Id(Long seatId);

    List<SeatReservation> findByBooking_Id(Long bookingId);
}
