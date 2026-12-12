package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.InvestigationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InvestigationNoteRepository extends JpaRepository<InvestigationNote, UUID> {
    List<InvestigationNote> findByIncidentIdOrderByCreatedAtDesc(UUID incidentId);
    long countByIncidentId(UUID incidentId);
}
