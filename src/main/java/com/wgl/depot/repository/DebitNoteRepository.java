package com.wgl.depot.repository;

import com.wgl.depot.entity.DebitNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DebitNoteRepository extends JpaRepository<DebitNote, Long> {
    List<DebitNote> findAllByOrderByDebitNoteIdDesc();
    List<DebitNote> findByCustomerNameIgnoreCaseOrderByDebitNoteIdDesc(String customerName);
}
