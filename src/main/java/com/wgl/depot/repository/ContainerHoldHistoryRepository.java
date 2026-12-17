package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerHoldHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContainerHoldHistoryRepository extends JpaRepository<ContainerHoldHistory, Long> {
    List<ContainerHoldHistory> findAllByOrderByHoldIdDesc();
    List<ContainerHoldHistory> findByContainerNumberIgnoreCaseOrderByHoldIdDesc(String containerNumber);
}
