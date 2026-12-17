package com.wgl.depot.repository;

import com.wgl.depot.entity.GeneralMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GeneralMasterRepository extends JpaRepository<GeneralMaster, Long> {
    List<GeneralMaster> findByGmReferenceCodeAndIsActiveTrueOrderBySortOrderAscGmNameAsc(String gmReferenceCode);
    List<GeneralMaster> findAllByOrderByGmReferenceCodeAscSortOrderAsc();
    Optional<GeneralMaster> findFirstByGmReferenceCodeAndGmCodeOrderByGmIdAsc(String gmReferenceCode, String gmCode);
}
