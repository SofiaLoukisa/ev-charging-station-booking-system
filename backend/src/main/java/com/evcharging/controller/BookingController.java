package com.evcharging.controller;

import com.evcharging.model.Booking;
import com.evcharging.model.ChargingStation;
import com.evcharging.model.Connector;
import com.evcharging.service.BookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication auth) {
        List<BookingResponse> bookings = bookingService.getUserBookings(auth.getName())
                .stream()
                .map(this::toBookingResponse)
                .toList();

        return ResponseEntity.ok(bookings);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        List<BookingResponse> bookings = bookingService.getAllBookings()
                .stream()
                .map(this::toBookingResponse)
                .toList();

        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBooking(@PathVariable Long id, Authentication auth) {
        boolean isAdmin = isAdmin(auth);

        return bookingService.getBookingById(id).map(booking -> {
            if (!isAdmin && !booking.getUser().getUsername().equals(auth.getName())) {
                return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
            }

            return ResponseEntity.ok(toBookingResponse(booking));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody BookingRequest req, Authentication auth) {
        try {
            Booking booking = bookingService.createBooking(
                    auth.getName(),
                    req.connectorId(),
                    req.stationId(),
                    LocalDate.parse(req.date()),
                    LocalTime.parse(req.startTime()),
                    LocalTime.parse(req.endTime())
            );

            return ResponseEntity.ok(toBookingResponse(booking));
        } catch (BookingService.BookingException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid booking request"));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> modifyBooking(@PathVariable Long id,
                                           @RequestBody BookingRequest req,
                                           Authentication auth) {
        boolean isAdmin = isAdmin(auth);

        try {
            Booking booking = bookingService.modifyBooking(
                    auth.getName(),
                    id,
                    LocalDate.parse(req.date()),
                    LocalTime.parse(req.startTime()),
                    LocalTime.parse(req.endTime()),
                    isAdmin
            );

            return ResponseEntity.ok(toBookingResponse(booking));
        } catch (BookingService.BookingException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid booking request"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> cancelBooking(@PathVariable Long id, Authentication auth) {
        boolean isAdmin = isAdmin(auth);

        try {
            Booking booking = bookingService.cancelBooking(auth.getName(), id, isAdmin);

            return ResponseEntity.ok(Map.of(
                    "message", "Booking cancelled",
                    "booking", toBookingResponse(booking)
            ));
        } catch (BookingService.BookingException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN")
        );
    }

    private BookingResponse toBookingResponse(Booking booking) {
        ChargingStation station = booking.getStation();
        Connector connector = booking.getConnector();

        StationSummary stationSummary = new StationSummary(
                station.getId(),
                station.getName(),
                station.getAddress(),
                station.getCity(),
                station.getCountry()
        );

        ConnectorSummary connectorSummary = new ConnectorSummary(
                connector.getId(),
                connector.getConnectorType(),
                connector.getPowerKw()
        );

        return new BookingResponse(
                booking.getId(),
                booking.getUser().getUsername(),
                stationSummary,
                connectorSummary,
                booking.getDate().toString(),
                booking.getStartTime().toString(),
                booking.getEndTime().toString(),
                booking.getStatus().name()
        );
    }

    public record BookingRequest(
            Long connectorId,
            Long stationId,
            String date,
            String startTime,
            String endTime
    ) {}

    public record BookingResponse(
            Long id,
            String driverUsername,
            StationSummary station,
            ConnectorSummary connector,
            String date,
            String startTime,
            String endTime,
            String status
    ) {}

    public record StationSummary(
            Long id,
            String name,
            String address,
            String city,
            String country
    ) {}

    public record ConnectorSummary(
            Long id,
            String connectorType,
            Double powerKw
    ) {}
}