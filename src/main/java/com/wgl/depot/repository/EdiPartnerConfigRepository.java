package com.wgl.depot.repository;

import com.wgl.depot.entity.EdiPartnerConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EdiPartnerConfigRepository extends JpaRepository<EdiPartnerConfig, Long> {
    List<EdiPartnerConfig> findAllByOrderByShippingLineAscMessageTypeAsc();
    Optional<EdiPartnerConfig> findFirstByShippingLineIgnoreCaseAndMessageTypeIgnoreCase(String shippingLine, String messageType);
}
