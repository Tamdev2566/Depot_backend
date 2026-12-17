package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrTariffMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MnrTariffMasterRepository extends JpaRepository<MnrTariffMaster, Long> {
    List<MnrTariffMaster> findByIsActiveTrueOrderByComponentCodeAscRepairCodeAsc();
    Optional<MnrTariffMaster> findFirstByComponentCodeAndRepairCodeAndSizeCode(String componentCode, String repairCode, String sizeCode);
}
