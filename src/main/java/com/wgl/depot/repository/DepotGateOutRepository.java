package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotGateOut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DepotGateOutRepository extends JpaRepository<DepotGateOut, Long> {
    List<DepotGateOut> findAllByOrderByDgoIdDesc();
    Optional<DepotGateOut> findFirstByGateInIdOrderByDgoIdDesc(Long gateInId);

    @Query("SELECT COUNT(o) FROM DepotGateOut o WHERE o.dgoOutDateTime >= :start AND o.dgoOutDateTime < :end")
    long countBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
