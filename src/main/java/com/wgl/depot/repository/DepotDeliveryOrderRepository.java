package com.wgl.depot.repository;

import com.wgl.depot.entity.DepotDeliveryOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DepotDeliveryOrderRepository extends JpaRepository<DepotDeliveryOrder, Long> {
    List<DepotDeliveryOrder> findAllByOrderByDoIdDesc();
    Optional<DepotDeliveryOrder> findByDoNumberIgnoreCase(String doNumber);
}
