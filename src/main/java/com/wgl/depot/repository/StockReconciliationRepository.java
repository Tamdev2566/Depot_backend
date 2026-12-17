package com.wgl.depot.repository;

import com.wgl.depot.entity.StockReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockReconciliationRepository extends JpaRepository<StockReconciliation, Long> {
    List<StockReconciliation> findAllByOrderByReconIdDesc();
}
