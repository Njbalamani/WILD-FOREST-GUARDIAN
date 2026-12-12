package com.wildforest.guardian.web;

import com.wildforest.guardian.domain.AuditLog;
import com.wildforest.guardian.dto.ApiDtos.AuditPageResponse;
import com.wildforest.guardian.dto.ApiDtos.AuditResponse;
import com.wildforest.guardian.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
public class AuditController {
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public AuditPageResponse list(@RequestParam(required = false) String entityType,
                                  @RequestParam(required = false) String entityId,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "25") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(200, Math.max(1, size));
        Page<AuditLog> result = auditService.list(entityType, entityId, PageRequest.of(safePage, safeSize));
        List<AuditResponse> items = result.getContent().stream().map(this::toResponse).toList();
        return new AuditPageResponse(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @GetMapping("/verify")
    public Map<String, Object> verify() {
        return auditService.verifyChain();
    }

    private AuditResponse toResponse(AuditLog log) {
        return new AuditResponse(log.getId(), log.getEntityType(), log.getEntityId(), log.getAction(),
                log.getActorUsername(), log.getActorRole(), log.getSummary(), log.getDetailsJson(),
                log.getIpAddress(), log.getOccurredAt(), log.getRecordHash(), log.getPrevHash());
    }
}
