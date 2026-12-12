package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.DroneSurvey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DroneSurveyRepository extends JpaRepository<DroneSurvey, UUID> {
    List<DroneSurvey> findAllByOrderBySurveyDateDesc();
}
