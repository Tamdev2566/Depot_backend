package com.wgl.depot.repository;

import com.wgl.depot.entity.ChargeCodeMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChargeCodeMasterRepository extends JpaRepository<ChargeCodeMaster, Long> {
    List<ChargeCodeMaster> findByIsActiveTrueOrderByDescriptionAsc();
}
