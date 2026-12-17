package com.wgl.depot.repository;

import com.wgl.depot.entity.TaxMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TaxMasterRepository extends JpaRepository<TaxMaster, Long> {
    List<TaxMaster> findAllByOrderByTaxRateDesc();
    Optional<TaxMaster> findByTaxCodeIgnoreCase(String taxCode);
}
