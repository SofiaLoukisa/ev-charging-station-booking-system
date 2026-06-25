package com.evcharging.controller;

import com.evcharging.model.ChargingStation;
import com.evcharging.repository.ChargingStationRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stations")
@CrossOrigin(origins = "*")
public class ChargingStationController {

    @Autowired
    private ChargingStationRepository stationRepository;

    /** GET /api/stations — list all stations (public) */
    @GetMapping
    public ResponseEntity<List<ChargingStation>> getAllStations() {
        return ResponseEntity.ok(stationRepository.findAll());
    }

    /** GET /api/stations/{id} — get station by ID (public) */
    @GetMapping("/{id}")
    public ResponseEntity<?> getStation(@PathVariable Long id) {
        return stationRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /** GET /api/stations/search?q=... — search stations (public) */
    @GetMapping("/search")
    public ResponseEntity<List<ChargingStation>> searchStations(@RequestParam String q) {
        return ResponseEntity.ok(stationRepository.searchStations(q));
    }

    /** GET /api/stations/nearby?lat=..&lng=..&radius=.. — find nearby stations (public) */
    @GetMapping("/nearby")
    public ResponseEntity<List<ChargingStation>> findNearby(
        @RequestParam double lat,
        @RequestParam double lng,
        @RequestParam(defaultValue = "0.5") double radius) {
        return ResponseEntity.ok(stationRepository.findNearby(lat, lng, radius));
    }

    /** POST /api/stations — create station (ADMIN only) */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChargingStation> createStation(@Valid @RequestBody ChargingStation station) {
        ChargingStation saved = stationRepository.save(station);
        return ResponseEntity.ok(saved);
    }

    /** PUT /api/stations/{id} — update station (ADMIN only) */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateStation(@PathVariable Long id,
                                            @Valid @RequestBody ChargingStation updated) {
        return stationRepository.findById(id).map(station -> {
            station.setName(updated.getName());
            station.setAddress(updated.getAddress());
            station.setLatitude(updated.getLatitude());
            station.setLongitude(updated.getLongitude());
            station.setCity(updated.getCity());
            station.setCountry(updated.getCountry());
            return ResponseEntity.ok(stationRepository.save(station));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** DELETE /api/stations/{id} — delete station (ADMIN only) */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteStation(@PathVariable Long id) {
        if (!stationRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        stationRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Station deleted"));
    }
}
