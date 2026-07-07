package com.flightsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flightsystem.model.Seat;

import jakarta.persistence.LockModeType;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByFlight_IdOrderBySeatRowAscSeatColumnAsc(Long flightId);

    Optional<Seat> findByIdAndFlight_Id(Long seatId, Long flightId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Seat> findFirstByFlight_IdAndAvailableTrueOrderBySeatRowAscSeatColumnAsc(Long flightId);

    List<Seat> findByFlight_IdAndAvailableFalse(Long flightId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s join fetch s.flight where s.id = :seatId")
    Optional<Seat> findLockedById(@Param("seatId") Long seatId);
}
