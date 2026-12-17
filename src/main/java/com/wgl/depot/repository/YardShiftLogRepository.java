package com.wgl.depot.repository;

import com.wgl.depot.entity.YardShiftLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface YardShiftLogRepository extends JpaRepository<YardShiftLog, Long> {
    List<YardShiftLog> findAllByOrderByShiftIdDesc();
    List<YardShiftLog> findByContainerNumberIgnoreCaseOrderByShiftIdDesc(String containerNumber);
}
