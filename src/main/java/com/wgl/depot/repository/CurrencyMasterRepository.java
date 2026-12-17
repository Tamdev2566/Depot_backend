package com.wgl.depot.repository;

import com.wgl.depot.entity.CurrencyMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CurrencyMasterRepository extends JpaRepository<CurrencyMaster, Long> {
    List<CurrencyMaster> findAllByOrderByCurrencyCodeAsc();
    Optional<CurrencyMaster> findByCurrencyCodeIgnoreCase(String currencyCode);
}
