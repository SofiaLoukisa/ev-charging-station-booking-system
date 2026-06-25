package com.evcharging.controller;

import com.evcharging.model.ChargingStation;
import com.evcharging.model.Connector;
import com.evcharging.repository.ChargingStationRepository;
import com.evcharging.repository.ConnectorRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/connectors")
@CrossOrigin(origins = "*")
public class ConnectorController {

    @Autowired
    private ConnectorRepository connectorRepository;

    @Autowired
    private ChargingStationRepository stationRepository;

    /** GET /api/connectors/station/{stationId} — get connectors for a station (public) */
    @GetMapping("/station/{stationId}")
    public ResponseEntity<List<Connector>> getConnectorsByStation(@PathVariable Long stationId) {
        return ResponseEntity.ok(connectorRepository.findByChargingStationId(stationId));
    }

    /** GET /api/connectors/{id} — get connector by ID (public) */
    @GetMapping("/{id}")
    public ResponseEntity<?> getConnector(@PathVariable Long id) {
        return connectorRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /** POST /api/connectors/station/{stationId} — add connector to station (ADMIN only) */
    @PostMapping("/station/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createConnector(@PathVariable Long stationId,
                                              @Valid @RequestBody Connector connector) {
        ChargingStation station = stationRepository.findById(stationId).orElse(null);
        if (station == null) return ResponseEntity.notFound().build();
        connector.setChargingStation(station);
        return ResponseEntity.ok(connectorRepository.save(connector));
    }

    /** PUT /api/connectors/{id} — update connector (ADMIN only) */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateConnector(@PathVariable Long id,
                                              @Valid @RequestBody Connector updated) {
        return connectorRepository.findById(id).map(connector -> {
            connector.setConnectorType(updated.getConnectorType());
            connector.setPowerKw(updated.getPowerKw());
            return ResponseEntity.ok(connectorRepository.save(connector));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** DELETE /api/connectors/{id} — delete connector (ADMIN only) */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteConnector(@PathVariable Long id) {
        if (!connectorRepository.existsById(id)) return ResponseEntity.notFound().build();
        connectorRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Connector deleted"));
    }
}
