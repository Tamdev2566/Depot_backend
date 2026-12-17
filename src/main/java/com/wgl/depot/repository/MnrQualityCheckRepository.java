package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrQualityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrQualityCheckRepository extends JpaRepository<MnrQualityCheck, Long> {
    List<MnrQualityCheck> findAllByOrderByQcIdDesc();
    List<MnrQualityCheck> findByContainerNumberIgnoreCaseOrderByQcIdDesc(String containerNumber);
}
