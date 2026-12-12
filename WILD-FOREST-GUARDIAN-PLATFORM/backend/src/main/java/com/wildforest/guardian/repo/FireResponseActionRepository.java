package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.FireResponseAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FireResponseActionRepository extends JpaRepository<FireResponseAction, UUID> {
    List<FireResponseAction> findByAssessmentIdOrderByPerformedAtDesc(UUID assessmentId);
    long countByAssessmentId(UUID assessmentId);
}
