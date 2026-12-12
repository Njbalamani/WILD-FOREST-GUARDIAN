package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildforest.guardian.domain.ConservationZone;
import com.wildforest.guardian.domain.FireResponseAction;
import com.wildforest.guardian.domain.FireRiskAssessment;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.ConservationZoneRepository;
import com.wildforest.guardian.repo.FireResponseActionRepository;
import com.wildforest.guardian.repo.FireRiskAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class FireService {
    private static final Map<FireWorkflowStatus, Set<FireWorkflowStatus>> TRANSITIONS = Map.of(
            FireWorkflowStatus.OPEN, EnumSet.of(FireWorkflowStatus.MONITORING, FireWorkflowStatus.CLOSED),
            FireWorkflowStatus.MONITORING, EnumSet.of(FireWorkflowStatus.RESPONSE_INITIATED, FireWorkflowStatus.CLOSED),
            FireWorkflowStatus.RESPONSE_INITIATED, EnumSet.of(FireWorkflowStatus.MONITORING, FireWorkflowStatus.CLOSED),
            FireWorkflowStatus.CLOSED, EnumSet.noneOf(FireWorkflowStatus.class));

    private final FireRiskAssessmentRepository assessments;
    private final FireResponseActionRepository actions;
    private final ConservationZoneRepository zones;
    private final AiClient aiClient;
    private final AuditService auditService;
    private final AccessPolicy accessPolicy;
    private final ObjectMapper objectMapper;
    private final CacheService cacheService;

    public FireService(FireRiskAssessmentRepository assessments, FireResponseActionRepository actions,
                       ConservationZoneRepository zones, AiClient aiClient, AuditService auditService,
                       AccessPolicy accessPolicy, ObjectMapper objectMapper, CacheService cacheService) {
        this.assessments = assessments;
        this.actions = actions;
        this.zones = zones;
        this.aiClient = aiClient;
        this.auditService = auditService;
        this.accessPolicy = accessPolicy;
        this.objectMapper = objectMapper;
        this.cacheService = cacheService;
    }

    @Transactional
    public FireAssessmentResponse estimate(FireEstimateRequest request) {
        ConservationZone zone = zones.findById(request.zoneId())
                .orElseThrow(() -> ApiException.notFound("Conservation zone not found"));
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("zone_name", zone.getName());
        inputs.put("temperature_c", request.temperatureC());
        inputs.put("humidity_pct", request.humidityPct());
        inputs.put("wind_speed_kph", request.windSpeedKph());
        inputs.put("vegetation_moisture_pct", request.vegetationMoisturePct());
        inputs.put("drought_index", request.droughtIndex());
        if (request.recentRainfallMm() != null) {
            inputs.put("recent_rainfall_mm", request.recentRainfallMm());
        }
        JsonNode result = aiClient.fireRisk(inputs);
        double score = Math.max(0, Math.min(100, result.path("risk_score").asDouble(0)));
        String levelRaw = result.path("risk_level").asText("MODERATE").toUpperCase(Locale.ROOT);
        RiskLevel level;
        try {
            level = RiskLevel.valueOf(levelRaw);
        } catch (IllegalArgumentException ex) {
            level = score >= 80 ? RiskLevel.EXTREME : score >= 60 ? RiskLevel.HIGH
                    : score >= 35 ? RiskLevel.MODERATE : RiskLevel.LOW;
        }
        String recommendations = joinRecommendations(result.path("recommendations"));
        String factorsJson;
        try {
            factorsJson = objectMapper.writeValueAsString(result.path("factors"));
        } catch (Exception ex) {
            factorsJson = "[]";
        }
        FireRiskAssessment assessment = FireRiskAssessment.builder()
                .zone(zone)
                .assessedAt(Instant.now())
                .riskLevel(level)
                .riskScore(score)
                .temperatureC(request.temperatureC())
                .humidityPct(request.humidityPct())
                .windSpeedKph(request.windSpeedKph())
                .vegetationMoisturePct(request.vegetationMoisturePct())
                .droughtIndex(request.droughtIndex())
                .factorsJson(factorsJson)
                .recommendations(recommendations)
                .modelSource(result.path("model").asText("transparent-weighted-fire-risk-v1"))
                .status(FireWorkflowStatus.OPEN)
                .createdBy(accessPolicy.currentUsername())
                .build();
        assessments.save(assessment);
        cacheService.evictPrefix("dashboard:");
        auditService.record("FIRE_RISK_ASSESSMENT", assessment.getId().toString(), "RISK_ESTIMATED",
                "Fire risk estimated for " + zone.getName() + ": " + level + " ("
                        + String.format(Locale.ROOT, "%.1f", score) + "/100). Internal early-warning record only.",
                Map.of("riskLevel", level.name(), "riskScore", score, "zone", zone.getName()));
        return toResponse(assessment);
    }

    public List<FireAssessmentResponse> list(FireWorkflowStatus status) {
        List<FireRiskAssessment> list = status == null ? assessments.findAllByOrderByAssessedAtDesc()
                : assessments.findByStatusInOrderByAssessedAtDesc(List.of(status));
        return list.stream().map(this::toResponse).toList();
    }

    public FireAssessmentResponse get(UUID id) {
        return assessments.findById(id).map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Fire-risk assessment not found"));
    }

    public List<FireActionResponse> listActions(UUID assessmentId) {
        if (!assessments.existsById(assessmentId)) {
            throw ApiException.notFound("Fire-risk assessment not found");
        }
        return actions.findByAssessmentIdOrderByPerformedAtDesc(assessmentId).stream().map(this::toActionResponse).toList();
    }

    @Transactional
    public FireActionResponse addAction(UUID assessmentId, FireActionRequest request) {
        FireRiskAssessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> ApiException.notFound("Fire-risk assessment not found"));
        String actionStatus = request.actionStatus() == null || request.actionStatus().isBlank()
                ? "LOGGED" : request.actionStatus().trim().toUpperCase(Locale.ROOT);
        FireResponseAction action = FireResponseAction.builder()
                .assessment(assessment)
                .action(request.action())
                .notes(request.notes())
                .performedBy(accessPolicy.currentUsername())
                .performedAt(Instant.now())
                .actionStatus(actionStatus)
                .build();
        actions.save(action);
        if (actionStatus.equals("RESPONSE_INITIATED")
                && assessment.getStatus() != FireWorkflowStatus.CLOSED) {
            assessment.setStatus(FireWorkflowStatus.RESPONSE_INITIATED);
            assessments.save(assessment);
        }
        cacheService.evictPrefix("dashboard:");
        auditService.record("FIRE_RISK_ASSESSMENT", assessment.getId().toString(), "RESPONSE_ACTION_LOGGED",
                "Internal response action recorded for " + assessment.getZone().getName() + ": " + request.action(),
                Map.of("actionStatus", actionStatus));
        return toActionResponse(action);
    }

    @Transactional
    public FireAssessmentResponse updateStatus(UUID id, FireStatusRequest request) {
        FireRiskAssessment assessment = assessments.findById(id)
                .orElseThrow(() -> ApiException.notFound("Fire-risk assessment not found"));
        if (request.status() == assessment.getStatus()) {
            throw ApiException.badRequest("Assessment is already in status " + request.status());
        }
        Set<FireWorkflowStatus> allowed = TRANSITIONS.getOrDefault(assessment.getStatus(), Set.of());
        if (!allowed.contains(request.status())) {
            throw ApiException.conflict("Invalid workflow transition " + assessment.getStatus() + " -> " + request.status());
        }
        FireWorkflowStatus previous = assessment.getStatus();
        assessment.setStatus(request.status());
        assessments.save(assessment);
        cacheService.evictPrefix("dashboard:");
        auditService.record("FIRE_RISK_ASSESSMENT", assessment.getId().toString(), "WORKFLOW_STATUS_CHANGED",
                "Fire-risk workflow " + previous + " -> " + request.status() + " for " + assessment.getZone().getName(),
                Map.of("note", request.note() == null ? "" : request.note()));
        return toResponse(assessment);
    }

    public FireAssessmentResponse toResponse(FireRiskAssessment a) {
        JsonNode factors;
        try {
            factors = a.getFactorsJson() == null ? objectMapper.createArrayNode()
                    : objectMapper.readTree(a.getFactorsJson());
        } catch (Exception ex) {
            factors = objectMapper.createArrayNode();
        }
        return new FireAssessmentResponse(a.getId(), a.getZone().getId(), a.getZone().getName(), a.getAssessedAt(),
                a.getRiskLevel().name(), a.getRiskScore(), a.getTemperatureC(), a.getHumidityPct(),
                a.getWindSpeedKph(), a.getVegetationMoisturePct(), a.getDroughtIndex(), factors,
                a.getRecommendations(), a.getModelSource(), a.getStatus().name(), a.getCreatedBy(),
                a.getCreatedAt(), actions.countByAssessmentId(a.getId()));
    }

    public FireActionResponse toActionResponse(FireResponseAction a) {
        return new FireActionResponse(a.getId(), a.getAssessment().getId(), a.getAction(), a.getNotes(),
                a.getPerformedBy(), a.getPerformedAt(), a.getActionStatus());
    }

    private String joinRecommendations(JsonNode node) {
        if (!node.isArray()) return node.asText("");
        List<String> items = new ArrayList<>();
        node.forEach(n -> items.add(n.asText()));
        return String.join("\n", items);
    }
}
