package com.wgl.depot.repository;

import com.wgl.depot.entity.StorageTariff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StorageTariffRepository extends JpaRepository<StorageTariff, Long> {
    List<StorageTariff> findAllByOrderByTariffIdAsc();
    List<StorageTariff> findByIsActiveTrueOrderByDayFromAsc();
}
