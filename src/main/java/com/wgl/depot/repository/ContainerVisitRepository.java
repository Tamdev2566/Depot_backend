package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ContainerVisitRepository extends JpaRepository<ContainerVisit, Long> {
    List<ContainerVisit> findByContainerNumberIgnoreCaseOrderByVisitIdDesc(String containerNumber);
    Optional<ContainerVisit> findByGateInId(Long gateInId);
}
