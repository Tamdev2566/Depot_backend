package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DepotNotificationRepository extends JpaRepository<DepotNotification, Long> {
    List<DepotNotification> findAllByOrderByNotificationIdDesc();
    boolean existsByReferenceKey(String referenceKey);
}
