package com.evcharging.repository;

import com.evcharging.model.ChargingSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ChargingSlotRepository extends JpaRepository<ChargingSlot, Long> {

    List<ChargingSlot> findByConnectorIdAndDate(Long connectorId, LocalDate date);

    List<ChargingSlot> findByConnectorIdAndDateOrderByStartTimeAsc(Long connectorId, LocalDate date);
}