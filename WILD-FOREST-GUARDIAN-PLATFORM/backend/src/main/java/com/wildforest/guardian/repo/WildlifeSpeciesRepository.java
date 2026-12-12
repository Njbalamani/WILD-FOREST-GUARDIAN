package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.WildlifeSpecies;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WildlifeSpeciesRepository extends JpaRepository<WildlifeSpecies, UUID> {
    List<WildlifeSpecies> findAllByOrderByCommonNameAsc();
    List<WildlifeSpecies> findByThreatenedTrueOrderByCommonNameAsc();
    Optional<WildlifeSpecies> findByScientificNameIgnoreCase(String scientificName);
    List<WildlifeSpecies> findByCommonNameContainingIgnoreCaseOrScientificNameContainingIgnoreCase(String common, String scientific);
    long countByThreatenedTrue();
}
