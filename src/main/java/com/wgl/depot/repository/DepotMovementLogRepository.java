package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotMovementLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public interface DepotMovementLogRepository extends JpaRepository<DepotMovementLog, Long> {
    List<DepotMovementLog> findTop10ByOrderByMovementDateDescMovementTimeDescLogIdDesc();
    List<DepotMovementLog> findAllByOrderByMovementDateDescMovementTimeDescLogIdDesc();

    default List<DepotMovementLog> findFiltered(
            String depot,
            String gateType,
            LocalDate startDate,
            LocalDate endDate,
            String status,
            String search
    ) {
        String dFilter = depot != null ? depot.trim() : "";
        String gtFilter = gateType != null ? gateType.trim() : "";
        String stFilter = status != null ? status.trim() : "";
        String qFilter = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        return findAllByOrderByMovementDateDescMovementTimeDescLogIdDesc().stream()
                .filter(m -> dFilter.isEmpty() || (m.getDepotName() != null && m.getDepotName().equalsIgnoreCase(dFilter)))
                .filter(m -> gtFilter.isEmpty() || (m.getGateType() != null && m.getGateType().equalsIgnoreCase(gtFilter)))
                .filter(m -> startDate == null || (m.getMovementDate() != null && !m.getMovementDate().isBefore(startDate)))
                .filter(m -> endDate == null || (m.getMovementDate() != null && !m.getMovementDate().isAfter(endDate)))
                .filter(m -> stFilter.isEmpty() || (m.getStatus() != null && m.getStatus().equalsIgnoreCase(stFilter)))
                .filter(m -> qFilter.isEmpty()
                        || (m.getContainerNumber() != null && m.getContainerNumber().toLowerCase(Locale.ROOT).contains(qFilter))
                        || (m.getTruckNumber() != null && m.getTruckNumber().toLowerCase(Locale.ROOT).contains(qFilter))
                        || (m.getEirNumber() != null && m.getEirNumber().toLowerCase(Locale.ROOT).contains(qFilter)))
                .toList();
    }

    long countByGateTypeIgnoreCaseAndMovementDate(String gateType, LocalDate date);
    long countByGateTypeIgnoreCaseAndMovementDateBetween(String gateType, LocalDate start, LocalDate end);
}
