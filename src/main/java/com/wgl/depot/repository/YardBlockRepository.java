package com.wgl.depot.repository;

import com.wgl.depot.entity.YardBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface YardBlockRepository extends JpaRepository<YardBlock, Long> {
    List<YardBlock> findByDepotIdOrderByZoneCodeAscBlockCodeAsc(Long depotId);
    List<YardBlock> findAllByOrderByDepotCodeAscZoneCodeAscBlockCodeAsc();
    Optional<YardBlock> findByDepotIdAndZoneCodeIgnoreCaseAndBlockCodeIgnoreCase(Long depotId, String zoneCode, String blockCode);
}
