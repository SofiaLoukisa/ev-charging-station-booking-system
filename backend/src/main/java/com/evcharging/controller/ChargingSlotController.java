package com.evcharging.controller;

import com.evcharging.model.Booking;
import com.evcharging.model.ChargingSlot;
import com.evcharging.repository.BookingRepository;
import com.evcharging.repository.ChargingSlotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/slots")
@CrossOrigin(origins = "*")
public class ChargingSlotController {

    @Autowired
    private ChargingSlotRepository slotRepository;

    @Autowired
    private BookingRepository bookingRepository;

    /**
     * GET /api/slots/connector/{id}?date=YYYY-MM-DD
     *
     * Returns only slots that are actually available.
     * Availability is calculated dynamically from CONFIRMED bookings.
     */
    @GetMapping("/connector/{connectorId}")
    public ResponseEntity<List<SlotAvailabilityResponse>> getAvailableSlots(
            @PathVariable Long connectorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<SlotAvailabilityResponse> allSlots = buildSlotAvailability(connectorId, date);

        List<SlotAvailabilityResponse> availableSlots = allSlots.stream()
                .filter(SlotAvailabilityResponse::available)
                .toList();

        return ResponseEntity.ok(availableSlots);
    }

    /**
     * GET /api/slots/connector/{id}/all?date=YYYY-MM-DD
     *
     * Returns all pre generated slots for display.
     * The available value is not taken from ChargingSlot.available anymore.
     * It is calculated from the bookings table.
     */
    @GetMapping("/connector/{connectorId}/all")
    public ResponseEntity<List<SlotAvailabilityResponse>> getAllSlots(
            @PathVariable Long connectorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(buildSlotAvailability(connectorId, date));
    }

    private List<SlotAvailabilityResponse> buildSlotAvailability(Long connectorId, LocalDate date) {
        List<ChargingSlot> slots = slotRepository.findByConnectorIdAndDateOrderByStartTimeAsc(connectorId, date);

        List<Booking> confirmedBookings = bookingRepository.findConfirmedBookingsByConnectorAndDate(
                connectorId,
                date
        );

        return slots.stream()
                .map(slot -> {
                    boolean isAvailable = confirmedBookings.stream()
                            .noneMatch(booking -> overlaps(
                                    slot.getStartTime(),
                                    slot.getEndTime(),
                                    booking.getStartTime(),
                                    booking.getEndTime()
                            ));

                    return new SlotAvailabilityResponse(
                            slot.getId(),
                            connectorId,
                            slot.getDate(),
                            slot.getStartTime(),
                            slot.getEndTime(),
                            isAvailable
                    );
                })
                .toList();
    }

    /**
     * Standard interval overlap check:
     *
     * existingStart < requestedEnd
     * AND
     * existingEnd > requestedStart
     */
    private boolean overlaps(LocalTime slotStart,
                             LocalTime slotEnd,
                             LocalTime bookingStart,
                             LocalTime bookingEnd) {
        return slotStart.isBefore(bookingEnd) && slotEnd.isAfter(bookingStart);
    }

    public record SlotAvailabilityResponse(
            Long id,
            Long connectorId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            boolean available
    ) {}
}