package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrLocationMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrLocationMasterRepository extends JpaRepository<MnrLocationMaster, Long> {
    List<MnrLocationMaster> findByIsActiveTrueOrderByLocationCodeAsc();
}
