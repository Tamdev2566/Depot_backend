package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ContainerAllocationRepository extends JpaRepository<ContainerAllocation, Long> {
    List<ContainerAllocation> findAllByOrderByAllocationIdDesc();
    List<ContainerAllocation> findByBookingIdOrderByAllocationIdDesc(Long bookingId);
    Optional<ContainerAllocation> findFirstByGateInIdAndStatus(Long gateInId, String status);
    Optional<ContainerAllocation> findFirstByBookingIdAndGateInIdAndStatus(Long bookingId, Long gateInId, String status);
    List<ContainerAllocation> findByStatusAndExpiresAtBefore(String status, LocalDateTime cutoff);
    long countByBookingIdAndStatus(Long bookingId, String status);
}
