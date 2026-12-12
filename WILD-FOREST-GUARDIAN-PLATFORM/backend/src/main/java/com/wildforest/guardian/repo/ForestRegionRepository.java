package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.ForestRegion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ForestRegionRepository extends JpaRepository<ForestRegion, UUID> {
    List<ForestRegion> findAllByOrderByNameAsc();
    Optional<ForestRegion> findByName(String name);

    @Query(value = "select * from forest_region f where ST_Intersects(f.geometry, ST_MakeEnvelope(:minLon, :minLat, :maxLon, :maxLat, 4326))", nativeQuery = true)
    List<ForestRegion> findIntersectingEnvelope(@Param("minLon") double minLon, @Param("minLat") double minLat,
                                                @Param("maxLon") double maxLon, @Param("maxLat") double maxLat);
}
