package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrComponentMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrComponentMasterRepository extends JpaRepository<MnrComponentMaster, Long> {
    List<MnrComponentMaster> findByIsActiveTrueOrderByComponentCodeAsc();
}
