package com.wgl.depot.repository;

import com.wgl.depot.entity.VehicleMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VehicleMasterRepository extends JpaRepository<VehicleMaster, Long> {
    List<VehicleMaster> findAllByOrderByVehicleNoAsc();
    Optional<VehicleMaster> findByVehicleNoIgnoreCase(String vehicleNo);
}
