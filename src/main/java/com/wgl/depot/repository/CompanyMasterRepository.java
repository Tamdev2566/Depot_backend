package com.wgl.depot.repository;

import com.wgl.depot.entity.CompanyMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CompanyMasterRepository extends JpaRepository<CompanyMaster, Long> {
    List<CompanyMaster> findAllByOrderByCompanyIdAsc();
    Optional<CompanyMaster> findByCompanyCodeIgnoreCase(String companyCode);
}
