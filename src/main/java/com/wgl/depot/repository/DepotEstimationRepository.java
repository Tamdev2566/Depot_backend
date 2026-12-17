package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotEstimation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DepotEstimationRepository extends JpaRepository<DepotEstimation, Long> {
    List<DepotEstimation> findAllByOrderByEstIdDesc();
    Optional<DepotEstimation> findFirstByGateInIdOrderByEstIdDesc(Long gateInId);
    Optional<DepotEstimation> findFirstByContainerNumberIgnoreCaseOrderByEstIdDesc(String containerNumber);

    @Query("SELECT COUNT(e) FROM DepotEstimation e WHERE e.workflowStatus IN ('DRAFT', 'SUBMITTED')")
    long countPendingEstimations();
}
