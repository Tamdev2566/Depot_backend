package com.wgl.depot.repository;

import com.wgl.depot.entity.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, Long> {
    List<PaymentReceipt> findAllByOrderByReceiptIdDesc();
    List<PaymentReceipt> findByCustomerNameIgnoreCaseOrderByReceiptIdDesc(String customerName);
    List<PaymentReceipt> findByInvoiceIdOrderByReceiptIdDesc(Long invoiceId);
}
