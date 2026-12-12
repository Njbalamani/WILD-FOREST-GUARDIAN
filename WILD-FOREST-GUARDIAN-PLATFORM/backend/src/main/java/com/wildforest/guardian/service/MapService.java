package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class MapService {
    public static final Set<String> LAYERS = Set.of("forests", "zones", "observations", "cameras",
            "changes", "incidents", "fire", "restoration");

    private final ForestRegionRepository forests;
    private final ConservationZoneRepository zones;
    private final WildlifeObservationRepository observations;
    private final CameraTrapRepository cameras;
    private final LandCoverChangeRepository changes;
    private final ConservationIncidentRepository incidents;
    private final FireRiskAssessmentRepository fireRisks;
    private final RestorationProjectRepository projects;
    private final GeoJsonUtil geo;
    private final AccessPolicy accessPolicy;

    public MapService(ForestRegionRepository forests, ConservationZoneRepository zones,
                      WildlifeObservationRepository observations, CameraTrapRepository cameras,
                      LandCoverChangeRepository changes, ConservationIncidentRepository incidents,
                      FireRiskAssessmentRepository fireRisks, RestorationProjectRepository projects,
                      GeoJsonUtil geo, AccessPolicy accessPolicy) {
        this.forests = forests;
        this.zones = zones;
        this.observations = observations;
        this.cameras = cameras;
        this.changes = changes;
        this.incidents = incidents;
        this.fireRisks = fireRisks;
        this.projects = projects;
        this.geo = geo;
        this.accessPolicy = accessPolicy;
    }

    @Transactional(readOnly = true)
    public MapFeatureCollection features(Set<String> requested) {
        Set<String> layers = requested == null || requested.isEmpty() ? LAYERS : requested;
        List<MapFeature> features = new ArrayList<>();
        boolean sensitive = accessPolicy.canViewSensitiveThreatened();

        if (layers.contains("forests")) {
            for (ForestRegion forest : forests.findAllByOrderByNameAsc()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "forests");
                p.put("name", forest.getName());
                p.put("regionType", forest.getRegionType().name());
                p.put("areaHectares", forest.getAreaHectares());
                p.put("dataSource", forest.getDataSource());
                features.add(feature(forest.getId().toString(), geo.toJson(forest.getGeometry()), p));
            }
        }
        if (layers.contains("zones")) {
            for (ConservationZone zone : zones.findAllByOrderByNameAsc()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "zones");
                p.put("name", zone.getName());
                p.put("zoneType", zone.getZoneType().name());
                p.put("protectionLevel", zone.getProtectionLevel());
                p.put("forestRegion", zone.getForestRegion().getName());
                features.add(feature(zone.getId().toString(), geo.toJson(zone.getGeometry()), p));
            }
        }
        if (layers.contains("observations")) {
            for (WildlifeObservation o : observations.findAllByOrderByObservedAtDesc()) {
                if (o.getLocation() == null) continue;
                boolean obscure = o.getSpecies().isThreatened() && !sensitive;
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "observations");
                p.put("name", o.getSpecies().getCommonName());
                p.put("scientificName", o.getSpecies().getScientificName());
                p.put("iucnStatus", o.getSpecies().getIucnStatus().name());
                p.put("threatened", o.getSpecies().isThreatened());
                p.put("verified", o.isVerified());
                p.put("count", o.getCount());
                p.put("method", o.getMethod().name());
                p.put("obscured", obscure);
                p.put("observedAt", o.getObservedAt().toString());
                features.add(feature(o.getId().toString(),
                        geo.toJson(obscure ? accessPolicy.obscure(o.getLocation()) : o.getLocation()), p));
            }
        }
        if (layers.contains("cameras")) {
            for (CameraTrap trap : cameras.findAllByOrderByNameAsc()) {
                boolean isSensitive = trap.isSensitive()
                        || (trap.getClassifiedSpecies() != null && trap.getClassifiedSpecies().isThreatened());
                boolean obscure = isSensitive && !sensitive;
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "cameras");
                p.put("name", trap.getName());
                p.put("active", trap.isActive());
                p.put("classificationStatus", trap.getClassificationStatus() == null ? "PENDING"
                        : trap.getClassificationStatus().name());
                p.put("obscured", obscure);
                p.put("sensitive", isSensitive);
                features.add(feature(trap.getId().toString(),
                        geo.toJson(obscure ? accessPolicy.obscure(trap.getLocation()) : trap.getLocation()), p));
            }
        }
        if (layers.contains("changes")) {
            for (LandCoverChange change : changes.findAllByOrderByDetectedAtDesc()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "changes");
                p.put("name", "Change " + change.getChangeType().name().replace('_', ' ').toLowerCase(Locale.ROOT));
                p.put("changeType", change.getChangeType().name());
                p.put("severity", change.getSeverity().name());
                p.put("status", change.getStatus().name());
                p.put("affectedAreaHa", change.getAffectedAreaHa());
                p.put("confidence", change.getConfidence());
                p.put("detectedAt", change.getDetectedAt().toString());
                features.add(feature(change.getId().toString(), geo.toJson(change.getGeometry()), p));
            }
        }
        if (layers.contains("incidents")) {
            for (ConservationIncident incident : incidents.findAllByOrderByReportedAtDesc()) {
                if (!accessPolicy.canViewIncident(incident) || incident.getLocation() == null) continue;
                boolean privileged = accessPolicy.currentRole() == Role.ADMIN
                        || accessPolicy.currentRole() == Role.CONSERVATION_OFFICER
                        || accessPolicy.currentRole() == Role.AUDITOR;
                boolean obscure = incident.isConfidential() && !privileged;
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "incidents");
                p.put("name", incident.getTitle());
                p.put("referenceCode", incident.getReferenceCode());
                p.put("category", incident.getCategory().name());
                p.put("severity", incident.getSeverity().name());
                p.put("status", incident.getStatus().name());
                p.put("confidential", incident.isConfidential());
                p.put("obscured", obscure);
                p.put("reportedAt", incident.getReportedAt().toString());
                features.add(feature(incident.getId().toString(),
                        geo.toJson(obscure ? accessPolicy.obscure(incident.getLocation()) : incident.getLocation()), p));
            }
        }
        if (layers.contains("fire")) {
            Map<UUID, FireRiskAssessment> latest = new LinkedHashMap<>();
            for (FireRiskAssessment assessment : fireRisks.findAllByOrderByAssessedAtDesc()) {
                latest.putIfAbsent(assessment.getZone().getId(), assessment);
            }
            for (FireRiskAssessment a : latest.values()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "fire");
                p.put("name", a.getZone().getName());
                p.put("riskLevel", a.getRiskLevel().name());
                p.put("riskScore", a.getRiskScore());
                p.put("workflowStatus", a.getStatus().name());
                p.put("modelSource", a.getModelSource());
                p.put("assessedAt", a.getAssessedAt().toString());
                p.put("estimateOnly", true);
                features.add(feature(a.getId().toString(), geo.toJson(a.getZone().getGeometry()), p));
            }
        }
        if (layers.contains("restoration")) {
            for (RestorationProject project : projects.findAllByOrderByNameAsc()) {
                if (project.getGeometry() == null) continue;
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("layer", "restoration");
                p.put("name", project.getName());
                p.put("status", project.getStatus().name());
                p.put("targetAreaHa", project.getTargetAreaHa());
                p.put("areaPlantedHa", project.getAreaPlantedHa());
                p.put("currentSurvivalRate", project.getCurrentSurvivalRate());
                features.add(feature(project.getId().toString(), geo.toJson(project.getGeometry()), p));
            }
        }
        return new MapFeatureCollection("FeatureCollection", features);
    }

    private MapFeature feature(String id, com.fasterxml.jackson.databind.JsonNode geometry, Map<String, Object> properties) {
        return new MapFeature("Feature", id, geometry, properties);
    }
}
