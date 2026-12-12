package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildforest.guardian.domain.AuditLog;
import com.wildforest.guardian.repo.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AuditService {
    private final AuditLogRepository repository;
    private final AccessPolicy accessPolicy;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repository, AccessPolicy accessPolicy, ObjectMapper objectMapper) {
        this.repository = repository;
        this.accessPolicy = accessPolicy;
        this.objectMapper = objectMapper;
    }

    public synchronized void record(String entityType, String entityId, String action, String summary, Object details) {
        String actor = accessPolicy.currentUsername();
        String role = Optional.ofNullable(accessPolicy.currentRole()).map(Enum::name).orElse("SYSTEM");
        append(entityType, entityId, action, summary, details, actor, role);
    }

    public synchronized void recordSystem(String entityType, String entityId, String action, String summary, Object details) {
        append(entityType, entityId, action, summary, details, "system", "SYSTEM");
    }

    private void append(String entityType, String entityId, String action, String summary, Object details,
                        String actor, String role) {
        String detailsJson = null;
        if (details != null) {
            try {
                detailsJson = objectMapper.writeValueAsString(details);
            } catch (Exception ex) {
                detailsJson = "{\"note\":\"details unavailable\"}";
            }
        }
        String prevHash = repository.findFirstByOrderByIdDesc()
                .map(AuditLog::getRecordHash).orElse("GENESIS");
        Instant occurredAt = Instant.now();
        String hash = hash(prevHash, entityType, entityId, action, actor, role, summary, detailsJson, occurredAt);
        AuditLog log = AuditLog.builder()
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .actorUsername(actor)
                .actorRole(role)
                .summary(summary)
                .detailsJson(detailsJson)
                .ipAddress(clientIp())
                .prevHash(prevHash)
                .recordHash(hash)
                .occurredAt(occurredAt)
                .build();
        repository.save(log);
    }

    public Page<AuditLog> list(String entityType, String entityId, Pageable pageable) {
        if (entityType != null && entityId != null) {
            return repository.findByEntityTypeAndEntityIdOrderByOccurredAtDesc(entityType, entityId, pageable);
        }
        if (entityType != null) {
            return repository.findByEntityTypeOrderByOccurredAtDesc(entityType, pageable);
        }
        return repository.findAllByOrderByOccurredAtDesc(pageable);
    }

    public Map<String, Object> verifyChain() {
        List<AuditLog> logs = repository.findAllByOrderByIdAsc();
        String prev = "GENESIS";
        int checked = 0;
        boolean valid = true;
        Long brokenAt = null;
        String reason = null;
        for (AuditLog log : logs) {
            String expected = hash(prev, log.getEntityType(), log.getEntityId(), log.getAction(),
                    log.getActorUsername(), log.getActorRole(), log.getSummary(), log.getDetailsJson(), log.getOccurredAt());
            if (!expected.equals(log.getRecordHash())) {
                valid = false;
                brokenAt = log.getId();
                reason = "Record hash mismatch";
                break;
            }
            if (log.getPrevHash() != null && !prev.equals(log.getPrevHash())) {
                valid = false;
                brokenAt = log.getId();
                reason = "Previous-hash linkage mismatch";
                break;
            }
            prev = log.getRecordHash();
            checked++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", valid);
        result.put("checkedRecords", checked);
        result.put("totalRecords", logs.size());
        if (brokenAt != null) {
            result.put("firstBrokenRecordId", brokenAt);
            result.put("reason", reason);
        }
        return result;
    }

    private String hash(String prevHash, String entityType, String entityId, String action, String actor,
                        String role, String summary, String details, Instant occurredAt) {
        String payload = String.join("\u001f",
                prevHash == null ? "" : prevHash,
                entityType == null ? "" : entityType,
                entityId == null ? "" : entityId,
                action == null ? "" : action,
                actor == null ? "" : actor,
                role == null ? "" : role,
                summary == null ? "" : summary,
                details == null ? "" : details,
                occurredAt.toString());
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Audit hash unavailable", ex);
        }
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception ex) {
            return null;
        }
    }
}
