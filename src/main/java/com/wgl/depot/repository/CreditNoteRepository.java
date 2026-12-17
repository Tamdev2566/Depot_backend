package com.wgl.depot.repository;

import com.wgl.depot.entity.CreditNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CreditNoteRepository extends JpaRepository<CreditNote, Long> {
    List<CreditNote> findAllByOrderByCreditNoteIdDesc();
    List<CreditNote> findByCustomerNameIgnoreCaseOrderByCreditNoteIdDesc(String customerName);
}
