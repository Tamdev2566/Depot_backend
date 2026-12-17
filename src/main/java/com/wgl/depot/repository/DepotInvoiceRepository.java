package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DepotInvoiceRepository extends JpaRepository<DepotInvoice, Long> {
    List<DepotInvoice> findAllByOrderByInvoiceIdDesc();
    List<DepotInvoice> findByContainerNoIgnoreCaseOrderByInvoiceIdDesc(String containerNo);
    Optional<DepotInvoice> findFirstByContainerNoIgnoreCaseAndModeIgnoreCaseAndStatusNot(String containerNo, String mode, String excludedStatus);

    @Query("SELECT COALESCE(SUM(i.grandTotal), 0) FROM DepotInvoice i WHERE i.status <> 'CANCELLED'")
    BigDecimal sumTotalRevenue();

    @Query("SELECT COALESCE(SUM(i.balanceAmount), 0) FROM DepotInvoice i WHERE i.status NOT IN ('PAID', 'CANCELLED')")
    BigDecimal sumTotalOutstanding();

    boolean existsByBillingKeyAndStatusNot(String billingKey, String excludedStatus);
}
