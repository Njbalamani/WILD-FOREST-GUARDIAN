package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.IncidentEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IncidentEvidenceRepository extends JpaRepository<IncidentEvidence, UUID> {
    List<IncidentEvidence> findByIncidentIdOrderByUploadedAtDesc(UUID incidentId);
    long countByIncidentId(UUID incidentId);
}
