package com.wildforest.guardian.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.wildforest.guardian.domain.Enums.*;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ApiDtos {
    private ApiDtos() {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record UserResponse(UUID id, String username, String displayName, String email, String role,
                               boolean active, boolean sensitiveLocationAccess, List<String> permissions) {}

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, UserResponse user) {}

    public record CreateUserRequest(@NotBlank @Size(max = 80) String username,
                                    @NotBlank @Size(min = 12, max = 100) String password,
                                    @NotBlank @Size(max = 120) String displayName,
                                    @NotBlank @Email @Size(max = 160) String email,
                                    @NotNull Role role,
                                    boolean sensitiveLocationAccess) {}

    public record UpdateUserRequest(Role role, Boolean active, Boolean sensitiveLocationAccess) {}

    public record ForestRequest(@NotBlank @Size(max = 160) String name,
                                @Size(max = 2000) String description,
                                @NotNull RegionType regionType,
                                @Positive Double areaHectares,
                                @NotNull JsonNode geometry) {}

    public record ForestResponse(UUID id, String name, String description, String regionType, Double areaHectares,
                                 JsonNode geometry, String dataSource, Instant createdAt, long zoneCount) {}

    public record ZoneRequest(@NotBlank @Size(max = 160) String name,
                              @NotNull UUID forestRegionId,
                              @NotNull ZoneType zoneType,
                              @Size(max = 60) String protectionLevel,
                              @NotNull JsonNode geometry) {}

    public record ZoneResponse(UUID id, String name, UUID forestRegionId, String forestRegionName, String zoneType,
                               String protectionLevel, JsonNode geometry, Instant createdAt) {}

    public record ObservationPointRequest(@NotBlank @Size(max = 160) String name,
                                          @NotNull UUID forestRegionId,
                                          @Size(max = 100) String habitatType,
                                          Double elevationM,
                                          @NotNull JsonNode location) {}

    public record ObservationPointResponse(UUID id, String name, UUID forestRegionId, String forestRegionName,
                                           String habitatType, Double elevationM, JsonNode location, Instant createdAt) {}

    public record ImageResponse(UUID id, String title, String sourceType, Instant captureDate, Double cloudCoverPct,
                                String sensor, JsonNode footprint, Long sizeBytes, Integer width, Integer height,
                                String checksumSha256, String uploadedBy, String dataSource, Instant createdAt) {}

    public record DroneSurveyRequest(@NotBlank @Size(max = 200) String name, String droneId, String pilot,
                                     @NotNull Instant surveyDate, Double flightAltitudeM, Double areaCoveredHa,
                                     @NotNull JsonNode footprint, SurveyStatus status, String notes) {}

    public record DroneSurveyResponse(UUID id, String name, String droneId, String pilot, Instant surveyDate,
                                      Double flightAltitudeM, Double areaCoveredHa, JsonNode footprint, String status,
                                      String notes, Instant createdAt) {}

    public record ChangeImageInfo(UUID id, String title, Instant captureDate, String sourceType) {}

    public record ChangeResponse(UUID id, ChangeImageInfo beforeImage, ChangeImageInfo afterImage, Instant detectedAt,
                                 String changeType, Double confidence, Double affectedAreaHa, String severity,
                                 JsonNode geometry, String algorithm, String summary, String status,
                                 String reviewedBy, Instant reviewedAt, String reviewNote, Instant createdAt) {}

    public record ChangeAnalyzeRequest(@NotNull UUID beforeImageId, @NotNull UUID afterImageId) {}

    public record ChangeReviewRequest(@NotNull ReviewStatus status, @Size(max = 2000) String note) {}

    public record SpeciesRequest(@NotBlank @Size(max = 160) String scientificName,
                                 @NotBlank @Size(max = 160) String commonName,
                                 @NotNull IucnStatus iucnStatus,
                                 @Size(max = 2000) String habitatNotes,
                                 @Size(max = 60) String conservationPriority) {}

    public record SpeciesResponse(UUID id, String scientificName, String commonName, String iucnStatus,
                                  boolean threatened, String habitatNotes, String conservationPriority, long observationCount) {}

    public record SpeciesSummary(UUID id, String commonName, String scientificName, String iucnStatus, boolean threatened) {}

    public record ObservationRequest(@NotNull UUID speciesId, UUID observationPointId, Instant observedAt,
                                     @NotNull @Positive Integer count, @NotNull ObservationMethod method,
                                     @DecimalMin("0.0") @DecimalMax("1.0") Double confidence,
                                     @Size(max = 2000) String notes, JsonNode location) {}

    public record ObservationResponse(UUID id, SpeciesSummary species, Instant observedAt, Integer count,
                                      String method, Double confidence, boolean verified, String verifiedBy,
                                      String notes, String observedBy, JsonNode location, boolean locationObscured,
                                      Instant createdAt) {}

    public record ObservationVerifyRequest(@NotNull Boolean verified, UUID correctedSpeciesId,
                                           @Size(max = 2000) String note) {}

    public record CameraTrapRequest(@NotBlank @Size(max = 160) String name, @NotNull UUID forestRegionId,
                                    Instant installedAt, boolean sensitive, @NotNull JsonNode location) {}

    public record CameraTrapResponse(UUID id, String name, UUID forestRegionId, String forestRegionName,
                                     Instant installedAt, boolean active, JsonNode location, boolean locationObscured,
                                     boolean sensitive, String classifiedLabel, Double classificationConfidence,
                                     String classificationStatus, SpeciesSummary classifiedSpecies, boolean hasImage,
                                     Instant imageCapturedAt, Instant updatedAt) {}

    public record Alternative(String label, double confidence) {}

    public record WildlifeClassificationResponse(String label, double confidence, List<Alternative> alternatives,
                                                 String model, String limitation, CameraTrapResponse cameraTrap,
                                                 ObservationResponse observation) {}

    public record CameraVerifyRequest(@NotNull UUID speciesId, @Size(max = 2000) String note) {}

    public record FireEstimateRequest(@NotNull UUID zoneId,
                                      @NotNull @DecimalMin("-20.0") @DecimalMax("60.0") Double temperatureC,
                                      @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double humidityPct,
                                      @NotNull @DecimalMin("0.0") @DecimalMax("200.0") Double windSpeedKph,
                                      @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double vegetationMoisturePct,
                                      @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double droughtIndex,
                                      Double recentRainfallMm) {}

    public record FireAssessmentResponse(UUID id, UUID zoneId, String zoneName, Instant assessedAt, String riskLevel,
                                         Double riskScore, Double temperatureC, Double humidityPct, Double windSpeedKph,
                                         Double vegetationMoisturePct, Double droughtIndex, JsonNode factors,
                                         String recommendations, String modelSource, String status, String createdBy,
                                         Instant createdAt, long responseActionCount) {}

    public record FireActionRequest(@NotBlank @Size(max = 500) String action, @Size(max = 2000) String notes,
                                    @Size(max = 40) String actionStatus) {}

    public record FireActionResponse(UUID id, UUID assessmentId, String action, String notes, String performedBy,
                                     Instant performedAt, String actionStatus) {}

    public record FireStatusRequest(@NotNull FireWorkflowStatus status, @Size(max = 2000) String note) {}

    public record ZoneHealthResponse(UUID zoneId, String zoneName, String forestRegionName, Double ndviLatest,
                                     Double ndviChangePct, long observationCount, long verifiedObservations,
                                     long openChanges, String latestRisk, Double healthScore, String healthLabel) {}

    public record TrendPoint(String period, double value) {}

    public record MetricSeries(String metricType, String unit, List<TrendPoint> points) {}

    public record FragmentationResponse(UUID forestRegionId, String forestRegionName, double areaHectares,
                                        long zoneCount, double edgeDensityMetersPerHa, double fragmentationIndex,
                                        String interpretation) {}

    public record BiodiversityTrendResponse(String direction, double slopePerMonth, double r2, int months,
                                           long totalObservations, String source, String limitation) {}

    public record RestorationProgressResponse(UUID projectId, String name, String status, Double targetAreaHa,
                                              Double areaPlantedHa, double progressPct, Double survivalRate,
                                              Double targetSurvivalRate, long activityCount, long totalSeedlings) {}

    public record EcologySummaryResponse(List<ZoneHealthResponse> zones, double averageHealthScore,
                                         List<MetricSeries> ndviSeries, BiodiversityTrendResponse biodiversityTrend,
                                         List<FragmentationResponse> fragmentation, List<RestorationProgressResponse> restoration,
                                         String dataCaveat) {}

    public record ProjectRequest(@NotBlank @Size(max = 200) String name, @NotNull UUID forestRegionId, UUID zoneId,
                                 @NotNull Instant startDate, Instant endDate,
                                 @NotNull @Positive Double targetAreaHa,
                                 @Size(max = 1000) String speciesPlanted, @Size(max = 120) String leadName,
                                 @DecimalMin("0.0") @DecimalMax("100.0") Double targetSurvivalRate,
                                 @Size(max = 2000) String description, JsonNode geometry) {}

    public record ProjectResponse(UUID id, String name, UUID forestRegionId, String forestRegionName, UUID zoneId,
                                  String zoneName, Instant startDate, Instant endDate, Double targetAreaHa,
                                  Double areaPlantedHa, String speciesPlanted, String status, String leadName,
                                  Double targetSurvivalRate, Double currentSurvivalRate, String description,
                                  JsonNode geometry, long activityCount, long totalSeedlings, double progressPct,
                                  Instant createdAt) {}

    public record ActivityRequest(@NotNull ActivityType activityType, Instant performedAt,
                                  @Size(max = 120) String team, @Min(0) Integer seedlingsPlanted,
                                  @Min(0) Integer survivalCount, @Size(max = 2000) String notes,
                                  Double areaPlantedHa) {}

    public record ActivityResponse(UUID id, UUID projectId, String activityType, Instant performedAt, String team,
                                   Integer seedlingsPlanted, Integer survivalCount, String notes,
                                   boolean evidenceAvailable, Instant createdAt) {}

    public record FieldOperationRequest(@Size(max = 40) String code, @NotBlank @Size(max = 200) String title,
                                        @NotNull OperationType operationType, @NotNull Instant scheduledDate,
                                        OperationStatus status, @Size(max = 120) String assignedTeam,
                                        @Min(1) Integer teamSize, @Size(max = 120) String leadName,
                                        UUID zoneId, @Size(max = 2000) String notes) {}

    public record FieldOperationResponse(UUID id, String code, String title, String operationType,
                                         Instant scheduledDate, Instant completedDate, String status,
                                         String assignedTeam, Integer teamSize, String leadName, UUID zoneId,
                                         String zoneName, String notes, Instant createdAt) {}

    public record IncidentRequest(@NotNull IncidentCategory category, @NotBlank @Size(max = 240) String title,
                                  @NotBlank @Size(max = 4000) String description, @NotNull Severity severity,
                                  UUID zoneId, Instant reportedAt, boolean confidential, JsonNode location) {}

    public record IncidentResponse(UUID id, String referenceCode, String category, String title, String description,
                                   String severity, String status, String reportedBy, String assignedTo, UUID zoneId,
                                   String zoneName, JsonNode location, boolean locationObscured, Instant reportedAt,
                                   Instant resolvedAt, String resolutionNotes, boolean confidential, Instant createdAt,
                                   Instant updatedAt, long noteCount, long evidenceCount) {}

    public record IncidentUpdateRequest(String assignedTo, Severity severity, IncidentStatus status,
                                        @Size(max = 3000) String resolutionNotes) {}

    public record NoteRequest(@NotBlank @Size(max = 4000) String note) {}

    public record NoteResponse(UUID id, String note, String author, Instant createdAt) {}

    public record EvidenceResponse(UUID id, String originalName, String contentType, Long sizeBytes,
                                   String checksumSha256, String description, String uploadedBy, Instant uploadedAt,
                                   boolean fileAvailable) {}

    public record MapFeature(String type, String id, JsonNode geometry, Map<String, Object> properties) {}

    public record MapFeatureCollection(String type, List<MapFeature> features) {}

    public record RecentItem(UUID id, String title, String subtitle, String status, Instant occurredAt) {}

    public record DashboardSummary(long forestRegions, long conservationZones, long observations,
                                   long observationsLast30Days, long threatenedSpecies, long unverifiedObservations,
                                   long pendingChanges, long highRiskZones, long openIncidents,
                                   long activeRestorationProjects, int activeCameraTraps, String aiServiceStatus,
                                   Double latestAverageNdvi, List<RecentItem> recentChanges, List<RecentItem> recentIncidents,
                                   List<RecentItem> recentRisk, List<TrendPoint> observationTrend, boolean demoData,
                                   String riskDisclaimer) {}

    public record AuditResponse(Long id, String entityType, String entityId, String action, String actorUsername,
                                String actorRole, String summary, String detailsJson, String ipAddress,
                                Instant occurredAt, String recordHash, String prevHash) {}

    public record AuditPageResponse(List<AuditResponse> items, int page, int size, long totalElements, int totalPages) {}

    public record MessageResponse(String message) {}
}
