package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepotMasterRepository extends JpaRepository<DepotMaster, Long> {
    List<DepotMaster> findByIsActiveTrueOrderByDepotNameAsc();
    Optional<DepotMaster> findByDepotCode(String depotCode);
    Optional<DepotMaster> findByDepotNameIgnoreCase(String depotName);
}
