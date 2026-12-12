package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.ConservationZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConservationZoneRepository extends JpaRepository<ConservationZone, UUID> {
    List<ConservationZone> findAllByOrderByNameAsc();
    List<ConservationZone> findByForestRegionIdOrderByNameAsc(UUID forestRegionId);
    long countByForestRegionId(UUID forestRegionId);
}
