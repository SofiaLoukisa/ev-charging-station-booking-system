package com.evcharging.repository;

import com.evcharging.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findByUserUsername(String username);

    List<Booking> findByStationId(Long stationId);

    @Query("SELECT b FROM Booking b WHERE b.connector.id = :connectorId " +
            "AND b.date = :date AND b.status = 'CONFIRMED'")
    List<Booking> findConfirmedBookingsByConnectorAndDate(@Param("connectorId") Long connectorId,
                                                          @Param("date") LocalDate date);

    @Query("SELECT b FROM Booking b WHERE b.connector.id = :connectorId " +
            "AND b.date = :date AND b.status = 'CONFIRMED' " +
            "AND b.startTime < :endTime AND b.endTime > :startTime")
    List<Booking> findOverlappingBookings(@Param("connectorId") Long connectorId,
                                          @Param("date") LocalDate date,
                                          @Param("startTime") LocalTime startTime,
                                          @Param("endTime") LocalTime endTime);

    @Query("SELECT b FROM Booking b WHERE b.connector.id = :connectorId " +
            "AND b.date = :date AND b.status = 'CONFIRMED' " +
            "AND b.startTime < :endTime AND b.endTime > :startTime " +
            "AND b.id <> :excludeId")
    List<Booking> findOverlappingBookingsExcluding(@Param("connectorId") Long connectorId,
                                                   @Param("date") LocalDate date,
                                                   @Param("startTime") LocalTime startTime,
                                                   @Param("endTime") LocalTime endTime,
                                                   @Param("excludeId") Long excludeId);
}