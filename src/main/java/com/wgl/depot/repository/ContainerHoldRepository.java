package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerHold;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContainerHoldRepository extends JpaRepository<ContainerHold, Long> {
    List<ContainerHold> findAllByOrderByHoldRecordIdDesc();
    List<ContainerHold> findByGateInIdOrderByHoldRecordIdDesc(Long gateInId);
    List<ContainerHold> findByGateInIdAndStatus(Long gateInId, String status);
    List<ContainerHold> findByContainerNumberIgnoreCaseOrderByHoldRecordIdDesc(String containerNumber);
    long countByGateInIdAndStatus(Long gateInId, String status);
}
