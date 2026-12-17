package com.wgl.depot.repository;

import com.wgl.depot.entity.TransporterMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransporterMasterRepository extends JpaRepository<TransporterMaster, Long> {
    List<TransporterMaster> findByIsActiveTrueOrderByTransporterNameAsc();
}
