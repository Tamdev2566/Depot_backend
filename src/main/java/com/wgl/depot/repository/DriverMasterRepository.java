package com.wgl.depot.repository;

import com.wgl.depot.entity.DriverMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DriverMasterRepository extends JpaRepository<DriverMaster, Long> {
    List<DriverMaster> findAllByOrderByDriverNameAsc();
    Optional<DriverMaster> findByDriverCodeIgnoreCase(String driverCode);
}
