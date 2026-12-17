package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContainerPhotoRepository extends JpaRepository<ContainerPhoto, Long> {
    List<ContainerPhoto> findAllByOrderByPhotoIdDesc();
    List<ContainerPhoto> findByContainerNumberIgnoreCaseOrderByPhotoIdDesc(String containerNumber);
}
