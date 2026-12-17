package com.wgl.depot.repository;

import com.wgl.depot.entity.MnrWorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MnrWorkOrderRepository extends JpaRepository<MnrWorkOrder, Long> {
    List<MnrWorkOrder> findAllByOrderByWoIdDesc();
    List<MnrWorkOrder> findByContainerNumberIgnoreCaseOrderByWoIdDesc(String containerNumber);
}
