package com.wgl.depot.repository;

import com.wgl.depot.entity.EdiTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EdiTransactionRepository extends JpaRepository<EdiTransaction, Long> {
    List<EdiTransaction> findAllByOrderByEdiIdDesc();
    boolean existsByMessageTypeIgnoreCaseAndContainerNumberIgnoreCaseAndGateInIdAndStatusIn(
            String messageType, String containerNumber, Long gateInId, List<String> statuses);
}
