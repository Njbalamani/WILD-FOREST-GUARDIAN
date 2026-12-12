package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.WildlifeObservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WildlifeObservationRepository extends JpaRepository<WildlifeObservation, UUID> {
    Page<WildlifeObservation> findAllByOrderByObservedAtDesc(Pageable pageable);
    List<WildlifeObservation> findAllByOrderByObservedAtDesc();
    List<WildlifeObservation> findBySpeciesIdOrderByObservedAtDesc(UUID speciesId);
    List<WildlifeObservation> findByVerifiedFalseOrderByObservedAtDesc();
    long countByVerifiedFalse();
    long countByObservedAtAfter(Instant after);
    long countBySpeciesId(UUID speciesId);
    long countByObservationPointForestRegionId(UUID forestRegionId);
    long countByObservationPointForestRegionIdAndVerifiedTrue(UUID forestRegionId);
    List<WildlifeObservation> findByCameraTrapIdOrderByObservedAtDesc(UUID cameraTrapId);
    java.util.Optional<WildlifeObservation> findFirstByCameraTrapIdOrderByObservedAtDesc(UUID cameraTrapId);

    @Query(value = "select count(distinct species_id) from wildlife_observation", nativeQuery = true)
    long countDistinctSpecies();

    @Query(value = "select to_char(observed_at at time zone 'UTC', 'YYYY-MM') as month, count(*) as total " +
            "from wildlife_observation group by 1 order by 1", nativeQuery = true)
    List<Object[]> monthlyObservationCounts();

    @Query(value = "select s.common_name, count(o.id) from wildlife_observation o " +
            "join wildlife_species s on s.id = o.species_id group by s.common_name order by count(o.id) desc", nativeQuery = true)
    List<Object[]> speciesObservationCounts();
}
