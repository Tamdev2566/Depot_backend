package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotBooking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DepotBookingRepository extends JpaRepository<DepotBooking, Long> {
    List<DepotBooking> findAllByOrderByBookingIdDesc();
    Optional<DepotBooking> findByBookingNumberIgnoreCase(String bookingNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM DepotBooking b WHERE LOWER(b.bookingNumber) = LOWER(:bookingNumber)")
    Optional<DepotBooking> findByBookingNumberForUpdate(@Param("bookingNumber") String bookingNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM DepotBooking b WHERE b.bookingId = :bookingId")
    Optional<DepotBooking> findByIdForUpdate(@Param("bookingId") Long bookingId);
}
