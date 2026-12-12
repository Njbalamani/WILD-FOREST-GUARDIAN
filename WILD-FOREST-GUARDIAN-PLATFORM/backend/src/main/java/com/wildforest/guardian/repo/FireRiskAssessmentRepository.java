package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.Enums.FireWorkflowStatus;
import com.wildforest.guardian.domain.Enums.RiskLevel;
import com.wildforest.guardian.domain.FireRiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FireRiskAssessmentRepository extends JpaRepository<FireRiskAssessment, UUID> {
    List<FireRiskAssessment> findAllByOrderByAssessedAtDesc();
    List<FireRiskAssessment> findByStatusInOrderByAssessedAtDesc(Collection<FireWorkflowStatus> statuses);
    Optional<FireRiskAssessment> findTopByZoneIdOrderByAssessedAtDesc(UUID zoneId);
    List<FireRiskAssessment> findTop5ByOrderByAssessedAtDesc();
    long countByRiskLevelInAndStatusNot(Collection<RiskLevel> levels, FireWorkflowStatus status);
}
