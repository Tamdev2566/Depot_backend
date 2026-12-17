package com.wgl.depot.repository;

import com.wgl.depot.entity.UserDepot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserDepotRepository extends JpaRepository<UserDepot, Long> {
    List<UserDepot> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
