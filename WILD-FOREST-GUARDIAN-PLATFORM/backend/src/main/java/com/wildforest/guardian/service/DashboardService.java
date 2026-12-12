package com.wildforest.guardian.service;

import com.wildforest.guardian.config.AppProperties;
import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class DashboardService {
    private final ForestRegionRepository forests;
    private final ConservationZoneRepository zones;
    private final WildlifeObservationRepository observations;
    private final WildlifeSpeciesRepository species;
    private final CameraTrapRepository cameras;
    private final LandCoverChangeRepository changes;
    private final FireRiskAssessmentRepository fireRisks;
    private final ConservationIncidentRepository incidents;
    private final RestorationProjectRepository projects;
    private final EnvironmentalMetricRepository metrics;
    private final AiClient aiClient;
    private final CacheService cacheService;
    private final AccessPolicy accessPolicy;
    private final AppProperties properties;

    public DashboardService(ForestRegionRepository forests, ConservationZoneRepository zones,
                            WildlifeObservationRepository observations, WildlifeSpeciesRepository species,
                            CameraTrapRepository cameras, LandCoverChangeRepository changes,
                            FireRiskAssessmentRepository fireRisks, ConservationIncidentRepository incidents,
                            RestorationProjectRepository projects, EnvironmentalMetricRepository metrics,
                            AiClient aiClient, CacheService cacheService, AccessPolicy accessPolicy,
                            AppProperties properties) {
        this.forests = forests;
        this.zones = zones;
        this.observations = observations;
        this.species = species;
        this.cameras = cameras;
        this.changes = changes;
        this.fireRisks = fireRisks;
        this.incidents = incidents;
        this.projects = projects;
        this.metrics = metrics;
        this.aiClient = aiClient;
        this.cacheService = cacheService;
        this.accessPolicy = accessPolicy;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        long observationCount = observations.count();
        long obs30 = observations.countByObservedAtAfter(Instant.now().minus(Duration.ofDays(30)));
        long threatened = species.countByThreatenedTrue();
        long unverified = observations.countByVerifiedFalse();
        long pending = changes.countByStatus(ReviewStatus.PENDING_REVIEW);
        long highRisk = fireRisks.countByRiskLevelInAndStatusNot(
                List.of(RiskLevel.HIGH, RiskLevel.EXTREME), FireWorkflowStatus.CLOSED);
        List<IncidentStatus> openStatuses = List.of(IncidentStatus.REPORTED, IncidentStatus.TRIAGED,
                IncidentStatus.INVESTIGATING, IncidentStatus.ESCALATED);
        long openIncidents = incidents.countByStatusIn(openStatuses);
        long activeProjects = projects.countByStatusIn(List.of(ProjectStatus.ACTIVE, ProjectStatus.MONITORING));

        List<RecentItem> recentChanges = changes.findAllByOrderByDetectedAtDesc().stream().limit(5)
                .map(c -> new RecentItem(c.getId(),
                        c.getChangeType().name().replace('_', ' '),
                        String.format(Locale.ROOT, "%.1f ha affected · %s confidence",
                                c.getAffectedAreaHa(), c.getConfidence() >= 0.75 ? "high" : "moderate"),
                        c.getStatus().name(), c.getDetectedAt()))
                .toList();

        List<RecentItem> recentIncidents = incidents.findTop5ByOrderByReportedAtDesc().stream()
                .filter(accessPolicy::canViewIncident)
                .map(i -> new RecentItem(i.getId(), i.getTitle(),
                        i.getReferenceCode() + " · " + i.getCategory().name().replace('_', ' '),
                        i.getStatus().name(), i.getReportedAt()))
                .toList();

        List<RecentItem> recentRisk = fireRisks.findTop5ByOrderByAssessedAtDesc().stream()
                .map(a -> new RecentItem(a.getId(), a.getZone().getName(),
                        "Estimated risk " + String.format(Locale.ROOT, "%.0f", a.getRiskScore()) + "/100",
                        a.getRiskLevel().name() + " · " + a.getStatus().name(), a.getAssessedAt()))
                .toList();

        List<TrendPoint> trend = new ArrayList<>();
        for (Object[] row : observations.monthlyObservationCounts()) {
            trend.add(new TrendPoint(String.valueOf(row[0]), ((Number) row[1]).doubleValue()));
            if (trend.size() >= 12) break;
        }

        Double avgNdvi = null;
        List<Double> latestNdvi = new ArrayList<>();
        for (ConservationZone zone : zones.findAllByOrderByNameAsc()) {
            metrics.findTopByZoneIdAndMetricTypeOrderByRecordedAtDesc(zone.getId(), MetricType.NDVI)
                    .ifPresent(m -> latestNdvi.add(m.getValue()));
        }
        if (!latestNdvi.isEmpty()) {
            avgNdvi = Math.round(latestNdvi.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 1000.0) / 1000.0;
        }

        String aiStatus = cacheService.getOrCompute("ai:status", String.class, Duration.ofSeconds(20),
                () -> aiClient.isUp() ? "ONLINE" : "OFFLINE").orElse("UNKNOWN");

        return new DashboardSummary(forests.count(), zones.count(), observationCount, obs30, threatened,
                unverified, pending, highRisk, openIncidents, activeProjects, (int) cameras.countByActiveTrue(),
                aiStatus, avgNdvi, recentChanges, recentIncidents, recentRisk, trend,
                properties.getDemo().isSeed(),
                "Fire-risk and health values are analytical estimates, not confirmed incidents. "
                        + "WildForest Guardian never contacts emergency services or authorities; "
                        + "follow your organisation's incident protocol.");
    }
}
