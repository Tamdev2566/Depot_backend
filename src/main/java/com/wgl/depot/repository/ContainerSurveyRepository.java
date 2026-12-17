package com.wgl.depot.repository;

import com.wgl.depot.entity.ContainerSurvey;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ContainerSurveyRepository extends JpaRepository<ContainerSurvey, Long> {
    List<ContainerSurvey> findAllByOrderBySurveyIdDesc();
    List<ContainerSurvey> findByContainerNumberIgnoreCaseOrderBySurveyIdDesc(String containerNumber);
    Optional<ContainerSurvey> findFirstByGateInIdOrderBySurveyIdDesc(Long gateInId);
    List<ContainerSurvey> findByStatusOrderBySurveyIdDesc(String status);
}
