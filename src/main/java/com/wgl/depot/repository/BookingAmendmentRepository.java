package com.wgl.depot.repository;

import com.wgl.depot.entity.BookingAmendment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingAmendmentRepository extends JpaRepository<BookingAmendment, Long> {
    List<BookingAmendment> findByBookingIdOrderByAmendmentIdDesc(Long bookingId);
}
