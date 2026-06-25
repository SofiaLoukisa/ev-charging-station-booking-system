package com.evcharging.service;

import com.evcharging.model.Booking;
import com.evcharging.model.ChargingStation;
import com.evcharging.model.Connector;
import com.evcharging.model.User;
import com.evcharging.repository.BookingRepository;
import com.evcharging.repository.ChargingStationRepository;
import com.evcharging.repository.ConnectorRepository;
import com.evcharging.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ConnectorRepository connectorRepository;

    @Autowired
    private ChargingStationRepository stationRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Creates a booking safely under concurrent access.
     *
     * The selected connector row is locked with PESSIMISTIC_WRITE before the
     * overlap check is performed. This prevents two simultaneous requests from
     * both passing the overlap check before either booking is committed.
     */
    @Transactional
    public Booking createBooking(String username,
                                 Long connectorId,
                                 Long stationId,
                                 LocalDate date,
                                 LocalTime startTime,
                                 LocalTime endTime) throws BookingException {

        validateTimeRange(date, startTime, endTime);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BookingException("User not found"));

        Connector connector = connectorRepository.findByIdForUpdate(connectorId)
                .orElseThrow(() -> new BookingException("Connector not found"));

        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new BookingException("Station not found"));

        if (connector.getChargingStation() == null ||
                !connector.getChargingStation().getId().equals(station.getId())) {
            throw new BookingException("Connector does not belong to the selected station");
        }

        List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                connectorId,
                date,
                startTime,
                endTime
        );

        if (!overlapping.isEmpty()) {
            throw new BookingException("This slot is already booked for the requested time period");
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setConnector(connector);
        booking.setStation(station);
        booking.setDate(date);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setStatus(Booking.BookingStatus.CONFIRMED);

        return bookingRepository.save(booking);
    }

    /**
     * Modifies an existing booking.
     *
     * DRIVER:
     * - can modify only their own booking
     *
     * ADMIN:
     * - can modify any booking
     *
     * Both roles:
     * - cannot modify cancelled/completed bookings
     * - cannot modify bookings after the reserved slot has started
     * - cannot move the booking into an overlapping time period
     */
    @Transactional
    public Booking modifyBooking(String username,
                                 Long bookingId,
                                 LocalDate newDate,
                                 LocalTime newStartTime,
                                 LocalTime newEndTime,
                                 boolean isAdmin) throws BookingException {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found"));

        if (!isAdmin && !booking.getUser().getUsername().equals(username)) {
            throw new BookingException("You can only modify your own bookings");
        }

        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new BookingException("Only confirmed bookings can be modified");
        }

        LocalDateTime originalSlotStart = LocalDateTime.of(
                booking.getDate(),
                booking.getStartTime()
        );

        if (LocalDateTime.now().isAfter(originalSlotStart)) {
            throw new BookingException("Cannot modify a booking after it has started");
        }

        validateTimeRange(newDate, newStartTime, newEndTime);

        Long connectorId = booking.getConnector().getId();

        /*
         * Critical concurrency protection:
         * lock the connector before checking whether the new time overlaps.
         */
        Connector lockedConnector = connectorRepository.findByIdForUpdate(connectorId)
                .orElseThrow(() -> new BookingException("Connector not found"));

        List<Booking> overlapping = bookingRepository.findOverlappingBookingsExcluding(
                lockedConnector.getId(),
                newDate,
                newStartTime,
                newEndTime,
                bookingId
        );

        if (!overlapping.isEmpty()) {
            throw new BookingException("The new time slot is already booked");
        }

        booking.setDate(newDate);
        booking.setStartTime(newStartTime);
        booking.setEndTime(newEndTime);

        return bookingRepository.save(booking);
    }

    /**
     * Backwards-compatible overload.
     *
     * If any older controller code calls modifyBooking without isAdmin,
     * it behaves as a normal DRIVER modification.
     */
    @Transactional
    public Booking modifyBooking(String username,
                                 Long bookingId,
                                 LocalDate newDate,
                                 LocalTime newStartTime,
                                 LocalTime newEndTime) throws BookingException {
        return modifyBooking(
                username,
                bookingId,
                newDate,
                newStartTime,
                newEndTime,
                false
        );
    }

    /**
     * Cancels a booking.
     *
     * DRIVER:
     * - can cancel only their own future bookings
     *
     * ADMIN:
     * - can cancel any booking
     */
    @Transactional
    public Booking cancelBooking(String username,
                                 Long bookingId,
                                 boolean isAdmin) throws BookingException {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found"));

        if (!isAdmin && !booking.getUser().getUsername().equals(username)) {
            throw new BookingException("You can only cancel your own bookings");
        }

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new BookingException("Booking is already cancelled");
        }

        if (!isAdmin) {
            LocalDateTime slotStart = LocalDateTime.of(
                    booking.getDate(),
                    booking.getStartTime()
            );

            if (LocalDateTime.now().isAfter(slotStart)) {
                throw new BookingException("Cannot cancel a booking after it has started");
            }
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        return bookingRepository.save(booking);
    }

    public List<Booking> getUserBookings(String username) {
        return bookingRepository.findByUserUsername(username);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    private void validateTimeRange(LocalDate date,
                                   LocalTime startTime,
                                   LocalTime endTime) throws BookingException {

        if (date == null || startTime == null || endTime == null) {
            throw new BookingException("Date, start time and end time are required");
        }

        if (!startTime.isBefore(endTime)) {
            throw new BookingException("Start time must be before end time");
        }

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        if (date.isBefore(today) || (date.isEqual(today) && startTime.isBefore(now))) {
            throw new BookingException("Cannot book a slot in the past");
        }
    }

    public static class BookingException extends Exception {
        public BookingException(String message) {
            super(message);
        }
    }
}