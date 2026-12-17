package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerWashing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContainerWashingRepository extends JpaRepository<ContainerWashing, Long> {
    List<ContainerWashing> findAllByOrderByWashIdDesc();
    List<ContainerWashing> findByContainerNumberIgnoreCaseOrderByWashIdDesc(String containerNumber);
}
