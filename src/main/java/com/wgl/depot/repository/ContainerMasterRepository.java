package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ContainerMasterRepository extends JpaRepository<ContainerMaster, Long> {
    Optional<ContainerMaster> findByContainerNumberIgnoreCase(String containerNumber);
    List<ContainerMaster> findAllByOrderByUpdatedAtDesc();
}
