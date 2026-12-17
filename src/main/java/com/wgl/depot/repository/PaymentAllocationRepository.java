package com.wgl.depot.repository;

import com.wgl.depot.entity.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, Long> {
    List<PaymentAllocation> findByReceiptIdOrderByAllocationIdAsc(Long receiptId);
    List<PaymentAllocation> findByInvoiceIdOrderByAllocationIdAsc(Long invoiceId);
}
