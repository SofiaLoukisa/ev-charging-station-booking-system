package com.evcharging.repository;

import com.evcharging.model.Connector;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConnectorRepository extends JpaRepository<Connector, Long> {

    List<Connector> findByChargingStationId(Long stationId);

    /**
     * Locks the selected connector row until the current transaction finishes.
     *
     * This prevents two concurrent booking requests for the same connector from
     * both passing the overlap check before either booking is saved.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Connector c WHERE c.id = :id")
    Optional<Connector> findByIdForUpdate(@Param("id") Long id);
}