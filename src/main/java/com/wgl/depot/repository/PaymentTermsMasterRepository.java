package com.wgl.depot.repository;

import com.wgl.depot.entity.PaymentTermsMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentTermsMasterRepository extends JpaRepository<PaymentTermsMaster, Long> {
    List<PaymentTermsMaster> findAllByOrderByCreditDaysAsc();
    Optional<PaymentTermsMaster> findByTermCodeIgnoreCase(String termCode);
}
