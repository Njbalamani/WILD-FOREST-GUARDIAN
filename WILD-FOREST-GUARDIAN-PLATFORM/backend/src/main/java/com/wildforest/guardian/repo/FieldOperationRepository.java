package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.Enums.OperationStatus;
import com.wildforest.guardian.domain.FieldOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FieldOperationRepository extends JpaRepository<FieldOperation, UUID> {
    List<FieldOperation> findAllByOrderByScheduledDateDesc();
    List<FieldOperation> findByStatusIn(Collection<OperationStatus> statuses);
    long countByStatusIn(Collection<OperationStatus> statuses);
}
