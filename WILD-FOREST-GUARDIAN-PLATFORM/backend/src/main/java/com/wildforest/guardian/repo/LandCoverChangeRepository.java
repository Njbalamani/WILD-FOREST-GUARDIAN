package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.LandCoverChange;
import com.wildforest.guardian.domain.Enums.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LandCoverChangeRepository extends JpaRepository<LandCoverChange, UUID> {
    List<LandCoverChange> findAllByOrderByDetectedAtDesc();
    List<LandCoverChange> findByStatusOrderByDetectedAtDesc(ReviewStatus status);
    long countByStatus(ReviewStatus status);
    long countBySeverityInAndStatusNot(List<com.wildforest.guardian.domain.Enums.Severity> severities, ReviewStatus status);
}
