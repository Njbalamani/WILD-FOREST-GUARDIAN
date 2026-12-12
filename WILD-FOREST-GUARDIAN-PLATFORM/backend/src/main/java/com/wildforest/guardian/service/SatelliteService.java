package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class SatelliteService {
    private final SatelliteImageRepository images;
    private final DroneSurveyRepository surveys;
    private final LandCoverChangeRepository changes;
    private final GeoJsonUtil geo;
    private final StorageService storage;
    private final AiClient aiClient;
    private final AuditService auditService;
    private final AccessPolicy accessPolicy;

    public SatelliteService(SatelliteImageRepository images, DroneSurveyRepository surveys,
                            LandCoverChangeRepository changes, GeoJsonUtil geo, StorageService storage,
                            AiClient aiClient, AuditService auditService, AccessPolicy accessPolicy) {
        this.images = images;
        this.surveys = surveys;
        this.changes = changes;
        this.geo = geo;
        this.storage = storage;
        this.aiClient = aiClient;
        this.auditService = auditService;
        this.accessPolicy = accessPolicy;
    }

    public record FileContent(byte[] bytes, String contentType) {}

    @Transactional
    public ImageResponse upload(MultipartFile file, String title, SourceType sourceType, Instant captureDate,
                                Double cloudCoverPct, String sensor, JsonNode footprint) {
        if (title == null || title.isBlank()) throw ApiException.badRequest("Title is required");
        if (sourceType == null) throw ApiException.badRequest("Source type is required");
        if (captureDate == null) throw ApiException.badRequest("Capture date is required");
        var geometry = geo.parseMultiPolygon(footprint);
        var stored = storage.saveImage(file, "satellite");
        SatelliteImage image = SatelliteImage.builder()
                .title(title.trim())
                .sourceType(sourceType)
                .captureDate(captureDate)
                .cloudCoverPct(cloudCoverPct)
                .sensor(sensor)
                .footprint(geometry)
                .storageKey(stored.key())
                .contentType(stored.contentType())
                .sizeBytes(stored.size())
                .width(stored.width())
                .height(stored.height())
                .checksumSha256(stored.sha256())
                .uploadedBy(accessPolicy.currentUsername())
                .dataSource("USER_UPLOAD")
                .build();
        images.save(image);
        auditService.record("SATELLITE_IMAGE", image.getId().toString(), "IMAGE_UPLOADED",
                "Uploaded imagery " + image.getTitle(),
                Map.of("sourceType", sourceType.name(), "sizeBytes", stored.size(), "sha256", stored.sha256()));
        return toResponse(image);
    }

    @Transactional(readOnly = true)
    public List<ImageResponse> listImages() {
        return images.findAllByOrderByCaptureDateDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ImageResponse getImage(UUID id) {
        return toResponse(requireImage(id));
    }

    @Transactional(readOnly = true)
    public FileContent content(UUID id) {
        SatelliteImage image = requireImage(id);
        return new FileContent(storage.read(image.getStorageKey()), image.getContentType());
    }

    @Transactional
    public ChangeResponse analyze(ChangeAnalyzeRequest request) {
        if (request.beforeImageId().equals(request.afterImageId())) {
            throw ApiException.badRequest("Select two different images for comparison");
        }
        SatelliteImage before = requireImage(request.beforeImageId());
        SatelliteImage after = requireImage(request.afterImageId());
        if (before.getCaptureDate().isAfter(after.getCaptureDate())) {
            throw ApiException.badRequest("The 'before' image must have an earlier capture date than the 'after' image");
        }
        byte[] beforeBytes = storage.read(before.getStorageKey());
        byte[] afterBytes = storage.read(after.getStorageKey());
        double[] bbox = geo.envelope(after.getFootprint());

        JsonNode result = aiClient.detectChange(beforeBytes, afterBytes, bbox);
        if (!result.path("change_detected").asBoolean(false)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No significant land-cover change was detected between these images. " +
                            "Try a pair with clearer seasonal or disturbance differences.");
        }
        JsonNode geojson = result.path("geojson");
        var geometry = geo.unionFeaturePolygons(geojson);
        double affected = result.path("affected_area_ha").asDouble(geo.approximateAreaHectares(geometry));
        double confidence = clamp(result.path("confidence").asDouble(0.6));
        String severity = result.path("severity").asText("MODERATE");
        String primary = result.path("primary_change_type").asText("VEGETATION_LOSS");
        ChangeType type = switch (primary.toUpperCase(Locale.ROOT)) {
            case "VEGETATION_LOSS", "DEFORESTATION" -> result.path("change_percent").asDouble(0) >= 10 || affected >= 25
                    ? ChangeType.DEFORESTATION : ChangeType.VEGETATION_DEGRADATION;
            case "VEGETATION_DEGRADATION" -> ChangeType.VEGETATION_DEGRADATION;
            case "VEGETATION_RECOVERY" -> ChangeType.VEGETATION_RECOVERY;
            case "WATER_CHANGE" -> ChangeType.WATER_CHANGE;
            case "URBAN_EXPANSION" -> ChangeType.URBAN_EXPANSION;
            default -> ChangeType.UNKNOWN;
        };
        Severity sev;
        try {
            sev = Severity.valueOf(severity.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            sev = affected >= 50 ? Severity.HIGH : Severity.MODERATE;
        }
        LandCoverChange change = LandCoverChange.builder()
                .beforeImage(before)
                .afterImage(after)
                .detectedAt(Instant.now())
                .changeType(type)
                .confidence(confidence)
                .affectedAreaHa(Math.max(0, affected))
                .severity(sev)
                .geometry(geometry)
                .algorithm(result.path("algorithm").asText("vegetation-index-difference"))
                .summary(result.path("summary").asText("Change detected by AI service"))
                .status(ReviewStatus.PENDING_REVIEW)
                .build();
        changes.save(change);
        auditService.record("LAND_COVER_CHANGE", change.getId().toString(), "CHANGE_DETECTED",
                "AI change detection produced a " + type + " candidate (" + String.format(Locale.ROOT, "%.1f", affected) + " ha)",
                Map.of("beforeImage", before.getId().toString(), "afterImage", after.getId().toString(),
                        "confidence", confidence, "model", change.getAlgorithm()));
        return toChangeResponse(change);
    }

    @Transactional(readOnly = true)
    public List<ChangeResponse> listChanges(ReviewStatus status) {
        List<LandCoverChange> list = status == null ? changes.findAllByOrderByDetectedAtDesc()
                : changes.findByStatusOrderByDetectedAtDesc(status);
        return list.stream().map(this::toChangeResponse).toList();
    }

    @Transactional
    public ChangeResponse review(UUID id, ChangeReviewRequest request) {
        LandCoverChange change = changes.findById(id)
                .orElseThrow(() -> ApiException.notFound("Change record not found"));
        if (change.getStatus() != ReviewStatus.PENDING_REVIEW && !"ADMIN".equals(
                Optional.ofNullable(accessPolicy.currentRole()).map(Enum::name).orElse(""))) {
            throw ApiException.conflict("This change has already been reviewed");
        }
        if (request.status() == ReviewStatus.PENDING_REVIEW) {
            throw ApiException.badRequest("Review must confirm or dismiss the change");
        }
        change.setStatus(request.status());
        change.setReviewedBy(accessPolicy.currentUsername());
        change.setReviewedAt(Instant.now());
        change.setReviewNote(request.note());
        changes.save(change);
        auditService.record("LAND_COVER_CHANGE", change.getId().toString(), "CHANGE_REVIEWED",
                "Change marked " + request.status(), Map.of("note", request.note() == null ? "" : request.note()));
        return toChangeResponse(change);
    }

    @Transactional
    public DroneSurveyResponse createSurvey(DroneSurveyRequest request) {
        var footprint = geo.parseMultiPolygon(request.footprint());
        DroneSurvey survey = DroneSurvey.builder()
                .name(request.name().trim())
                .droneId(request.droneId())
                .pilot(request.pilot())
                .surveyDate(request.surveyDate())
                .flightAltitudeM(request.flightAltitudeM())
                .areaCoveredHa(request.areaCoveredHa() != null ? request.areaCoveredHa() : geo.approximateAreaHectares(footprint))
                .footprint(footprint)
                .status(request.status() == null ? SurveyStatus.PLANNED : request.status())
                .notes(request.notes())
                .build();
        surveys.save(survey);
        auditService.record("DRONE_SURVEY", survey.getId().toString(), "SURVEY_CREATED",
                "Registered drone survey " + survey.getName(), Map.of("status", survey.getStatus().name()));
        return toSurveyResponse(survey);
    }

    @Transactional(readOnly = true)
    public List<DroneSurveyResponse> listSurveys() {
        return surveys.findAllByOrderBySurveyDateDesc().stream().map(this::toSurveyResponse).toList();
    }

    private double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private SatelliteImage requireImage(UUID id) {
        return images.findById(id).orElseThrow(() -> ApiException.notFound("Satellite image not found"));
    }

    public ImageResponse toResponse(SatelliteImage image) {
        return new ImageResponse(image.getId(), image.getTitle(), image.getSourceType().name(), image.getCaptureDate(),
                image.getCloudCoverPct(), image.getSensor(), geo.toJson(image.getFootprint()), image.getSizeBytes(),
                image.getWidth(), image.getHeight(), image.getChecksumSha256(), image.getUploadedBy(),
                image.getDataSource(), image.getCreatedAt());
    }

    public ChangeResponse toChangeResponse(LandCoverChange c) {
        ChangeImageInfo before = new ChangeImageInfo(c.getBeforeImage().getId(), c.getBeforeImage().getTitle(),
                c.getBeforeImage().getCaptureDate(), c.getBeforeImage().getSourceType().name());
        ChangeImageInfo after = new ChangeImageInfo(c.getAfterImage().getId(), c.getAfterImage().getTitle(),
                c.getAfterImage().getCaptureDate(), c.getAfterImage().getSourceType().name());
        return new ChangeResponse(c.getId(), before, after, c.getDetectedAt(), c.getChangeType().name(),
                c.getConfidence(), c.getAffectedAreaHa(), c.getSeverity().name(), geo.toJson(c.getGeometry()),
                c.getAlgorithm(), c.getSummary(), c.getStatus().name(), c.getReviewedBy(), c.getReviewedAt(),
                c.getReviewNote(), c.getCreatedAt());
    }

    public DroneSurveyResponse toSurveyResponse(DroneSurvey s) {
        return new DroneSurveyResponse(s.getId(), s.getName(), s.getDroneId(), s.getPilot(), s.getSurveyDate(),
                s.getFlightAltitudeM(), s.getAreaCoveredHa(), geo.toJson(s.getFootprint()), s.getStatus().name(),
                s.getNotes(), s.getCreatedAt());
    }
}
