package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class RestorationService {
    private final RestorationProjectRepository projects;
    private final RestorationActivityRepository activities;
    private final FieldOperationRepository operations;
    private final ForestRegionRepository forests;
    private final ConservationZoneRepository zones;
    private final GeoJsonUtil geo;
    private final StorageService storage;
    private final AuditService auditService;
    private final AccessPolicy accessPolicy;

    public RestorationService(RestorationProjectRepository projects, RestorationActivityRepository activities,
                              FieldOperationRepository operations, ForestRegionRepository forests,
                              ConservationZoneRepository zones, GeoJsonUtil geo, StorageService storage,
                              AuditService auditService, AccessPolicy accessPolicy) {
        this.projects = projects;
        this.activities = activities;
        this.operations = operations;
        this.forests = forests;
        this.zones = zones;
        this.geo = geo;
        this.storage = storage;
        this.auditService = auditService;
        this.accessPolicy = accessPolicy;
    }

    public record FileContent(byte[] bytes, String contentType) {}

    public List<ProjectResponse> listProjects() {
        return projects.findAllByOrderByNameAsc().stream().map(this::toProjectResponse).toList();
    }

    public ProjectResponse getProject(UUID id) {
        return toProjectResponse(requireProject(id));
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        ForestRegion forest = forests.findById(request.forestRegionId())
                .orElseThrow(() -> ApiException.notFound("Forest region not found"));
        ConservationZone zone = null;
        if (request.zoneId() != null) {
            zone = zones.findById(request.zoneId()).orElseThrow(() -> ApiException.notFound("Zone not found"));
        }
        RestorationProject project = RestorationProject.builder()
                .name(request.name().trim())
                .forestRegion(forest)
                .zone(zone)
                .startDate(request.startDate())
                .endDate(request.endDate())
                .targetAreaHa(request.targetAreaHa())
                .areaPlantedHa(0.0)
                .speciesPlanted(request.speciesPlanted())
                .status(ProjectStatus.PLANNED)
                .leadName(request.leadName())
                .targetSurvivalRate(request.targetSurvivalRate())
                .description(request.description())
                .geometry(request.geometry() == null || request.geometry().isNull()
                        ? null : geo.parseMultiPolygon(request.geometry()))
                .build();
        projects.save(project);
        auditService.record("RESTORATION_PROJECT", project.getId().toString(), "PROJECT_CREATED",
                "Created restoration project " + project.getName(),
                Map.of("targetAreaHa", project.getTargetAreaHa(), "forest", forest.getName()));
        return toProjectResponse(project);
    }

    public List<ActivityResponse> listActivities(UUID projectId) {
        return activities.findByProjectIdOrderByPerformedAtDesc(projectId).stream().map(this::toActivityResponse).toList();
    }

    @Transactional
    public ActivityResponse addActivity(UUID projectId, ActivityRequest request) {
        RestorationProject project = requireProject(projectId);
        RestorationActivity activity = RestorationActivity.builder()
                .project(project)
                .activityType(request.activityType())
                .performedAt(request.performedAt() == null ? Instant.now() : request.performedAt())
                .team(request.team())
                .seedlingsPlanted(request.seedlingsPlanted())
                .survivalCount(request.survivalCount())
                .notes(request.notes())
                .build();
        activities.save(activity);
        if (request.areaPlantedHa() != null && request.areaPlantedHa() > 0) {
            double current = project.getAreaPlantedHa() == null ? 0 : project.getAreaPlantedHa();
            project.setAreaPlantedHa(Math.min(project.getTargetAreaHa(), current + request.areaPlantedHa()));
        }
        if (project.getStatus() == ProjectStatus.PLANNED) {
            project.setStatus(ProjectStatus.ACTIVE);
        }
        recalculateSurvival(project);
        projects.save(project);
        auditService.record("RESTORATION_PROJECT", project.getId().toString(), "ACTIVITY_LOGGED",
                "Logged " + request.activityType() + " activity for " + project.getName(),
                Map.of("seedlingsPlanted", request.seedlingsPlanted() == null ? 0 : request.seedlingsPlanted()));
        return toActivityResponse(activity);
    }

    @Transactional
    public ActivityResponse uploadEvidence(UUID activityId, MultipartFile file) {
        RestorationActivity activity = activities.findById(activityId)
                .orElseThrow(() -> ApiException.notFound("Restoration activity not found"));
        var stored = storage.saveEvidence(file, "restoration");
        activity.setEvidenceKey(stored.key());
        activity.setEvidenceContentType(stored.contentType());
        activities.save(activity);
        auditService.record("RESTORATION_ACTIVITY", activity.getId().toString(), "EVIDENCE_UPLOADED",
                "Uploaded evidence for restoration activity", Map.of("sha256", stored.sha256(),
                        "contentType", stored.contentType()));
        return toActivityResponse(activity);
    }

    public FileContent activityEvidence(UUID activityId) {
        RestorationActivity activity = activities.findById(activityId)
                .orElseThrow(() -> ApiException.notFound("Restoration activity not found"));
        if (activity.getEvidenceKey() == null) throw ApiException.notFound("No evidence attached to this activity");
        return new FileContent(storage.read(activity.getEvidenceKey()), activity.getEvidenceContentType());
    }

    public List<FieldOperationResponse> listOperations() {
        return operations.findAllByOrderByScheduledDateDesc().stream().map(this::toOperationResponse).toList();
    }

    @Transactional
    public FieldOperationResponse createOperation(FieldOperationRequest request) {
        ConservationZone zone = null;
        if (request.zoneId() != null) {
            zone = zones.findById(request.zoneId()).orElseThrow(() -> ApiException.notFound("Zone not found"));
        }
        String code = request.code() == null || request.code().isBlank()
                ? "WFG-OPS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : request.code().trim().toUpperCase();
        FieldOperation operation = FieldOperation.builder()
                .code(code)
                .title(request.title().trim())
                .operationType(request.operationType())
                .scheduledDate(request.scheduledDate())
                .status(request.status() == null ? OperationStatus.SCHEDULED : request.status())
                .assignedTeam(request.assignedTeam())
                .teamSize(request.teamSize())
                .leadName(request.leadName())
                .zone(zone)
                .notes(request.notes())
                .build();
        operations.save(operation);
        auditService.record("FIELD_OPERATION", operation.getId().toString(), "OPERATION_CREATED",
                "Scheduled field operation " + operation.getCode() + " - " + operation.getTitle(),
                Map.of("type", operation.getOperationType().name()));
        return toOperationResponse(operation);
    }

    private void recalculateSurvival(RestorationProject project) {
        List<RestorationActivity> all = activities.findByProjectIdOrderByPerformedAtDesc(project.getId());
        long totalPlanted = all.stream().map(RestorationActivity::getSeedlingsPlanted)
                .filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
        RestorationActivity latest = all.stream()
                .filter(a -> a.getSurvivalCount() != null)
                .max(java.util.Comparator.comparing(RestorationActivity::getPerformedAt))
                .orElse(null);
        if (totalPlanted > 0 && latest != null) {
            double rate = Math.min(100, latest.getSurvivalCount() * 100.0 / totalPlanted);
            project.setCurrentSurvivalRate(Math.round(rate * 10.0) / 10.0);
        }
    }

    private RestorationProject requireProject(UUID id) {
        return projects.findById(id).orElseThrow(() -> ApiException.notFound("Restoration project not found"));
    }

    public ProjectResponse toProjectResponse(RestorationProject p) {
        List<RestorationActivity> acts = activities.findByProjectIdOrderByPerformedAtDesc(p.getId());
        long seedlings = acts.stream().map(RestorationActivity::getSeedlingsPlanted)
                .filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
        double progress = p.getTargetAreaHa() == null || p.getTargetAreaHa() == 0 ? 0
                : Math.min(100, Math.round((p.getAreaPlantedHa() == null ? 0 : p.getAreaPlantedHa())
                / p.getTargetAreaHa() * 1000.0) / 10.0);
        return new ProjectResponse(p.getId(), p.getName(), p.getForestRegion().getId(), p.getForestRegion().getName(),
                p.getZone() == null ? null : p.getZone().getId(), p.getZone() == null ? null : p.getZone().getName(),
                p.getStartDate(), p.getEndDate(), p.getTargetAreaHa(), p.getAreaPlantedHa(), p.getSpeciesPlanted(),
                p.getStatus().name(), p.getLeadName(), p.getTargetSurvivalRate(), p.getCurrentSurvivalRate(),
                p.getDescription(), geo.toJson(p.getGeometry()), acts.size(), seedlings, progress, p.getCreatedAt());
    }

    public ActivityResponse toActivityResponse(RestorationActivity a) {
        return new ActivityResponse(a.getId(), a.getProject().getId(), a.getActivityType().name(), a.getPerformedAt(),
                a.getTeam(), a.getSeedlingsPlanted(), a.getSurvivalCount(), a.getNotes(),
                a.getEvidenceKey() != null, a.getCreatedAt());
    }

    public FieldOperationResponse toOperationResponse(FieldOperation o) {
        return new FieldOperationResponse(o.getId(), o.getCode(), o.getTitle(), o.getOperationType().name(),
                o.getScheduledDate(), o.getCompletedDate(), o.getStatus().name(), o.getAssignedTeam(),
                o.getTeamSize(), o.getLeadName(), o.getZone() == null ? null : o.getZone().getId(),
                o.getZone() == null ? null : o.getZone().getName(), o.getNotes(), o.getCreatedAt());
    }
}
