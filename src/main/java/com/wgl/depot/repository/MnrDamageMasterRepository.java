package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrDamageMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrDamageMasterRepository extends JpaRepository<MnrDamageMaster, Long> {
    List<MnrDamageMaster> findByIsActiveTrueOrderByDamageCodeAsc();
}
