package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.ObservationPoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ObservationPointRepository extends JpaRepository<ObservationPoint, UUID> {
    List<ObservationPoint> findAllByOrderByNameAsc();
    List<ObservationPoint> findByForestRegionIdOrderByNameAsc(UUID forestRegionId);
}
