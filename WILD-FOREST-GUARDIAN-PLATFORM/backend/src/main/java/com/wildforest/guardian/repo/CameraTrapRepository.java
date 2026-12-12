package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.CameraTrap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CameraTrapRepository extends JpaRepository<CameraTrap, UUID> {
    List<CameraTrap> findAllByOrderByNameAsc();
    long countByActiveTrue();
    long countByClassificationStatus(com.wildforest.guardian.domain.Enums.ClassificationStatus status);
}
