package com.wgl.depot.repository;

import com.wgl.depot.entity.YardSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface YardSlotRepository extends JpaRepository<YardSlot, Long> {
    List<YardSlot> findByDepotIdOrderBySlotCodeAsc(Long depotId);
    List<YardSlot> findAllByOrderBySlotCodeAsc();
    Optional<YardSlot> findFirstBySlotCodeIgnoreCaseOrderBySlotIdAsc(String slotCode);
    Optional<YardSlot> findFirstByDepotIdAndShortCodeIgnoreCaseAndOccupiedGateInIdIsNullOrderBySlotIdAsc(Long depotId, String shortCode);
    Optional<YardSlot> findFirstByDepotIdAndShortCodeIgnoreCaseOrderBySlotIdAsc(Long depotId, String shortCode);
    Optional<YardSlot> findFirstByOccupiedGateInId(Long gateInId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM YardSlot s WHERE s.slotId = :slotId")
    Optional<YardSlot> findByIdForUpdate(@Param("slotId") Long slotId);
}
