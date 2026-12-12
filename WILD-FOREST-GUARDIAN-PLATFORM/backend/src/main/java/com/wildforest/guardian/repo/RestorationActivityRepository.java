package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.Enums.ActivityType;
import com.wildforest.guardian.domain.RestorationActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RestorationActivityRepository extends JpaRepository<RestorationActivity, UUID> {
    List<RestorationActivity> findByProjectIdOrderByPerformedAtDesc(UUID projectId);
    Optional<RestorationActivity> findTopByProjectIdAndActivityTypeOrderByPerformedAtDesc(UUID projectId, ActivityType type);
    long countByProjectId(UUID projectId);
}
