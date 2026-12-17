package com.wgl.depot.repository;

import com.wgl.depot.entity.PortMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PortMasterRepository extends JpaRepository<PortMaster, Long> {
    List<PortMaster> findAllByOrderByPortNameAsc();
    Optional<PortMaster> findByPortCodeIgnoreCase(String portCode);
}
