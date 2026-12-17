package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotGateIn;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DepotGateInRepository extends JpaRepository<DepotGateIn, Long> {
    List<DepotGateIn> findAllByOrderByDgiDateDescDgiIdDesc();
    List<DepotGateIn> findByDgiStatusNotOrderByDgiDateDescDgiIdDesc(String status);
    List<DepotGateIn> findByDgiConNumberIgnoreCaseOrderByDgiIdDesc(String containerNumber);
    Optional<DepotGateIn> findFirstByDgiConNumberIgnoreCaseOrderByDgiIdDesc(String containerNumber);
    Optional<DepotGateIn> findFirstByDgiConNumberIgnoreCaseAndDgiStatusNotOrderByDgiIdDesc(String containerNumber, String status);

    @Query("SELECT COUNT(g) FROM DepotGateIn g WHERE g.dgiStatus <> 'GATE_OUT'")
    long countInYard();

    @Query("SELECT COUNT(g) FROM DepotGateIn g WHERE g.dgiStatus <> 'GATE_OUT' AND g.dgiDoNotLift = true")
    long countDoNotLift();

    @Query("SELECT g FROM DepotGateIn g WHERE (LOWER(g.dgiConNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(COALESCE(g.dgiBkgNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))) ORDER BY g.dgiDate DESC, g.dgiId DESC")
    List<DepotGateIn> searchAll(@Param("search") String search);

    long countByDgiDate(LocalDate date);
    long countByDgiDateBetween(LocalDate start, LocalDate end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM DepotGateIn g WHERE g.dgiId = :id")
    Optional<DepotGateIn> findByIdForUpdate(@Param("id") Long id);
}
