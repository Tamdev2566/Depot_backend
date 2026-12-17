package com.wgl.depot.repository;

import com.wgl.depot.entity.SurveyDamageItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SurveyDamageItemRepository extends JpaRepository<SurveyDamageItem, Long> {
    List<SurveyDamageItem> findBySurveyIdOrderByDamageItemIdAsc(Long surveyId);
    void deleteBySurveyId(Long surveyId);
}
