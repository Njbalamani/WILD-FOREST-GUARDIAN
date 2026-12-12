package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.ConservationIncident;
import com.wildforest.guardian.domain.Enums.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ConservationIncidentRepository extends JpaRepository<ConservationIncident, UUID> {
    List<ConservationIncident> findAllByOrderByReportedAtDesc();
    List<ConservationIncident> findByStatusInOrderByReportedAtDesc(Collection<IncidentStatus> statuses);
    List<ConservationIncident> findByStatusNotInOrderByReportedAtDesc(Collection<IncidentStatus> statuses);
    List<ConservationIncident> findTop5ByOrderByReportedAtDesc();
    long countByStatusIn(Collection<IncidentStatus> statuses);
    long countByReportedAtAfter(Instant after);
}
