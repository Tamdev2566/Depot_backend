package com.wgl.depot.repository;

import com.wgl.depot.entity.HoldReasonMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HoldReasonMasterRepository extends JpaRepository<HoldReasonMaster, Long> {
    List<HoldReasonMaster> findAllByOrderByHoldTypeAsc();
    Optional<HoldReasonMaster> findByReasonCodeIgnoreCase(String reasonCode);
}
