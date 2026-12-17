package com.wgl.depot.repository;

import com.wgl.depot.entity.CustomerMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerMasterRepository extends JpaRepository<CustomerMaster, Long> {
    List<CustomerMaster> findByIsActiveTrueOrderByCustomerNameAsc();
    List<CustomerMaster> findByCustomerTypeAndIsActiveTrueOrderByCustomerNameAsc(String customerType);
    Optional<CustomerMaster> findByCustomerCode(String customerCode);
}
