package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrRepairMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrRepairMasterRepository extends JpaRepository<MnrRepairMaster, Long> {
    List<MnrRepairMaster> findByIsActiveTrueOrderByRepairCodeAsc();
}
