package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByOrderByOccurredAtDesc(Pageable pageable);
    Page<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(String entityType, String entityId, Pageable pageable);
    Page<AuditLog> findByEntityTypeOrderByOccurredAtDesc(String entityType, Pageable pageable);
    Optional<AuditLog> findFirstByOrderByIdDesc();
    List<AuditLog> findAllByOrderByIdAsc();
    long countByOccurredAtAfter(java.time.Instant after);
}
