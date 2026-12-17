package com.wgl.depot.repository;

import com.wgl.depot.entity.EstimateRevision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EstimateRevisionRepository extends JpaRepository<EstimateRevision, Long> {
    List<EstimateRevision> findByEstimationIdOrderByRevisionNoDesc(Long estimationId);
}
