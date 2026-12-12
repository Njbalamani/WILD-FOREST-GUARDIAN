package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.repo.*;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Polygon;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class EcologyService {
    private final ConservationZoneRepository zones;
    private final ForestRegionRepository forests;
    private final EnvironmentalMetricRepository metrics;
    private final WildlifeObservationRepository observations;
    private final LandCoverChangeRepository changes;
    private final FireRiskAssessmentRepository fireRisks;
    private final RestorationProjectRepository projects;
    private final RestorationActivityRepository activities;
    private final GeoJsonUtil geo;
    private final AiClient aiClient;

    public EcologyService(ConservationZoneRepository zones, ForestRegionRepository forests,
                          EnvironmentalMetricRepository metrics, WildlifeObservationRepository observations,
                          LandCoverChangeRepository changes, FireRiskAssessmentRepository fireRisks,
                          RestorationProjectRepository projects, RestorationActivityRepository activities,
                          GeoJsonUtil geo, AiClient aiClient) {
        this.zones = zones;
        this.forests = forests;
        this.metrics = metrics;
        this.observations = observations;
        this.changes = changes;
        this.fireRisks = fireRisks;
        this.projects = projects;
        this.activities = activities;
        this.geo = geo;
        this.aiClient = aiClient;
    }

    public EcologySummaryResponse summary() {
        List<ConservationZone> zoneList = zones.findAllByOrderByNameAsc();
        List<LandCoverChange> pendingChanges = changes.findByStatusOrderByDetectedAtDesc(ReviewStatus.PENDING_REVIEW);
        List<ZoneHealthResponse> healths = new ArrayList<>();
        for (ConservationZone zone : zoneList) {
            List<EnvironmentalMetric> ndviMetrics = metrics.findByZoneIdAndMetricTypeOrderByRecordedAtAsc(
                    zone.getId(), MetricType.NDVI);
            Double latestNdvi = ndviMetrics.isEmpty() ? null
                    : ndviMetrics.get(ndviMetrics.size() - 1).getValue();
            Double changePct = null;
            if (ndviMetrics.size() >= 2) {
                double first = ndviMetrics.get(0).getValue();
                double last = ndviMetrics.get(ndviMetrics.size() - 1).getValue();
                if (first > 0) changePct = round1((last - first) / first * 100);
            }
            long obsCount = observations.countByObservationPointForestRegionId(zone.getForestRegion().getId());
            long verified = observations.countByObservationPointForestRegionIdAndVerifiedTrue(
                    zone.getForestRegion().getId());
            double zoneArea = Math.max(geo.approximateAreaHectares(zone.getGeometry()), 1);
            double affected = 0;
            int intersectingChanges = 0;
            for (LandCoverChange change : pendingChanges) {
                if (change.getGeometry().intersects(zone.getGeometry())) {
                    intersectingChanges++;
                    affected += change.getAffectedAreaHa();
                }
            }
            FireRiskAssessment risk = fireRisks.findTopByZoneIdOrderByAssessedAtDesc(zone.getId()).orElse(null);
            double fireScore = risk == null ? 70 : (100 - risk.getRiskScore());
            double ndviScore = latestNdvi == null ? 50 : clamp(latestNdvi / 0.8 * 100);
            double trendScore = changePct == null ? 50 : clamp(50 + changePct * 4);
            double verifiedScore = obsCount == 0 ? 50 : clamp(verified * 100.0 / obsCount);
            double changeScore = clamp(100 - (affected / zoneArea * 100) * 2 - intersectingChanges * 3);
            double score = round1(ndviScore * 0.35 + trendScore * 0.15 + verifiedScore * 0.15
                    + changeScore * 0.20 + fireScore * 0.15);
            healths.add(new ZoneHealthResponse(zone.getId(), zone.getName(), zone.getForestRegion().getName(),
                    latestNdvi, changePct, obsCount, verified, intersectingChanges,
                    risk == null ? "UNKNOWN" : risk.getRiskLevel().name(), score, healthLabel(score)));
        }
        double average = healths.isEmpty() ? 0
                : round1(healths.stream().mapToDouble(h -> h.healthScore() == null ? 0 : h.healthScore()).average().orElse(0));

        List<MetricSeries> series = new ArrayList<>();
        series.add(buildSeries(MetricType.NDVI, recentMetrics(MetricType.NDVI)));
        series.add(buildSeries(MetricType.SOIL_MOISTURE_PCT, recentMetrics(MetricType.SOIL_MOISTURE_PCT)));

        BiodiversityTrendResponse trend = biodiversityTrend();
        List<FragmentationResponse> fragmentation = forests.findAllByOrderByNameAsc().stream()
                .map(this::fragmentation).toList();
        List<RestorationProgressResponse> restoration = projects.findAllByOrderByNameAsc().stream()
                .map(this::progress).toList();

        return new EcologySummaryResponse(healths, average, series, trend, fragmentation, restoration,
                "Health scores and fragmentation indices are transparent analytical proxies computed from submitted data, "
                        + "not certified ecological assessments. Demo seed metrics are synthetic (source SYNTHETIC_DEMO).");
    }

    public BiodiversityTrendResponse biodiversityTrend() {
        List<Object[]> rows = observations.monthlyObservationCounts();
        if (rows.size() < 3) {
            return new BiodiversityTrendResponse("INSUFFICIENT_DATA", 0, 0, rows.size(), 0, "LOCAL_DESCRIPTIVE",
                    "At least three months of observation data are required for a trend estimate.");
        }
        long total = 0;
        List<Map<String, Object>> payload = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("period", String.valueOf(row[0]));
            point.put("count", ((Number) row[1]).doubleValue());
            payload.add(point);
            total += ((Number) row[1]).longValue();
        }
        try {
            JsonNode result = aiClient.biodiversityTrend(payload);
            String direction = result.path("direction").asText("STABLE");
            return new BiodiversityTrendResponse(direction, result.path("slope_per_month").asDouble(0),
                    result.path("r2").asDouble(0), rows.size(), total, "AI_SERVICE",
                    "Trend fitted to monthly observation counts; observation effort and detectability are not corrected, "
                            + "so this is not a population estimate.");
        } catch (Exception ex) {
            return localTrend(rows, total);
        }
    }

    private BiodiversityTrendResponse localTrend(List<Object[]> rows, long total) {
        int n = rows.size();
        double[] x = new double[n];
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = i;
            y[i] = ((Number) rows.get(i)[1]).doubleValue();
        }
        double meanX = Arrays.stream(x).average().orElse(0);
        double meanY = Arrays.stream(y).average().orElse(0);
        double num = 0, den = 0;
        for (int i = 0; i < n; i++) {
            num += (x[i] - meanX) * (y[i] - meanY);
            den += Math.pow(x[i] - meanX, 2);
        }
        double slope = den == 0 ? 0 : num / den;
        double intercept = meanY - slope * meanX;
        double ssTot = 0, ssRes = 0;
        for (int i = 0; i < n; i++) {
            double pred = intercept + slope * x[i];
            ssTot += Math.pow(y[i] - meanY, 2);
            ssRes += Math.pow(y[i] - pred, 2);
        }
        double r2 = ssTot == 0 ? 0 : Math.max(0, 1 - ssRes / ssTot);
        String direction = slope > 0.1 ? "INCREASING" : slope < -0.1 ? "DECREASING" : "STABLE";
        return new BiodiversityTrendResponse(direction, round2(slope), round2(r2), n, total,
                "LOCAL_DESCRIPTIVE_OLS",
                "AI service unavailable: local descriptive OLS fallback. Observation counts are not corrected for effort.");
    }

    private List<EnvironmentalMetric> recentMetrics(MetricType type) {
        return metrics.findTop200ByMetricTypeOrderByRecordedAtAsc(type);
    }

    private MetricSeries buildSeries(MetricType type, List<EnvironmentalMetric> values) {
        Map<String, List<Double>> byMonth = new TreeMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);
        for (EnvironmentalMetric m : values) {
            byMonth.computeIfAbsent(fmt.format(m.getRecordedAt()), k -> new ArrayList<>()).add(m.getValue());
        }
        List<TrendPoint> points = byMonth.entrySet().stream()
                .map(e -> new TrendPoint(e.getKey(),
                        round2(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0))))
                .collect(Collectors.toList());
        String unit = values.isEmpty() ? "" : values.get(0).getUnit();
        return new MetricSeries(type.name(), unit, points);
    }

    private FragmentationResponse fragmentation(ForestRegion region) {
        double areaHa = region.getAreaHectares() == null ? geo.approximateAreaHectares(region.getGeometry())
                : region.getAreaHectares();
        long zoneCount = zones.countByForestRegionId(region.getId());
        double perimeterM = perimeterMeters(region.getGeometry());
        double edgeDensity = perimeterM / Math.max(areaHa, 1);
        double index = round1(Math.min(100, zoneCount / Math.sqrt(Math.max(areaHa, 1)) * 100 + edgeDensity * 10));
        String interpretation = index < 20 ? "LOW_FRAGMENTATION" : index < 45 ? "MODERATE_FRAGMENTATION"
                : index < 70 ? "HIGH_FRAGMENTATION" : "VERY_HIGH_FRAGMENTATION";
        return new FragmentationResponse(region.getId(), region.getName(), round1(areaHa), zoneCount,
                round2(edgeDensity), index, interpretation);
    }

    private double perimeterMeters(Geometry geometry) {
        double total = 0;
        for (int i = 0; i < geometry.getNumGeometries(); i++) {
            if (!(geometry.getGeometryN(i) instanceof Polygon p)) continue;
            total += ringLengthMeters(p.getExteriorRing());
            for (int h = 0; h < p.getNumInteriorRing(); h++) {
                total += ringLengthMeters(p.getInteriorRingN(h));
            }
        }
        return total;
    }

    private double ringLengthMeters(LineString ring) {
        double total = 0;
        Coordinate[] coords = ring.getCoordinates();
        for (int i = 0; i < coords.length - 1; i++) {
            Coordinate a = coords[i];
            Coordinate b = coords[i + 1];
            double meanLat = Math.toRadians((a.y + b.y) / 2);
            double dx = (b.x - a.x) * 111320 * Math.cos(meanLat);
            double dy = (b.y - a.y) * 110574;
            total += Math.sqrt(dx * dx + dy * dy);
        }
        return total;
    }

    private RestorationProgressResponse progress(RestorationProject project) {
        List<RestorationActivity> acts = activities.findByProjectIdOrderByPerformedAtDesc(project.getId());
        long seedlings = acts.stream().map(RestorationActivity::getSeedlingsPlanted)
                .filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
        double planted = project.getAreaPlantedHa() == null ? 0 : project.getAreaPlantedHa();
        double progress = project.getTargetAreaHa() == null || project.getTargetAreaHa() == 0 ? 0
                : Math.min(100, round1(planted / project.getTargetAreaHa() * 100));
        return new RestorationProgressResponse(project.getId(), project.getName(), project.getStatus().name(),
                project.getTargetAreaHa(), project.getAreaPlantedHa(), progress, project.getCurrentSurvivalRate(),
                project.getTargetSurvivalRate(), acts.size(), seedlings);
    }

    private String healthLabel(double score) {
        if (score >= 75) return "GOOD";
        if (score >= 55) return "FAIR";
        if (score >= 35) return "STRESSED";
        return "CRITICAL";
    }

    private double clamp(double v) {
        return Math.max(0, Math.min(100, v));
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
