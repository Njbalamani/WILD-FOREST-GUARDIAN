package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.*;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class BiodiversityService {

    private final WildlifeSpeciesRepository speciesRepo;
    private final WildlifeObservationRepository observations;
    private final CameraTrapRepository cameras;
    private final ObservationPointRepository points;
    private final ForestRegionRepository forests;
    private final GeoJsonUtil geo;
    private final StorageService storage;
    private final AiClient aiClient;
    private final AuditService auditService;
    private final AccessPolicy accessPolicy;

    public BiodiversityService(WildlifeSpeciesRepository speciesRepo, WildlifeObservationRepository observations,
                               CameraTrapRepository cameras, ObservationPointRepository points,
                               ForestRegionRepository forests, GeoJsonUtil geo, StorageService storage,
                               AiClient aiClient, AuditService auditService, AccessPolicy accessPolicy) {
        this.speciesRepo = speciesRepo;
        this.observations = observations;
        this.cameras = cameras;
        this.points = points;
        this.forests = forests;
        this.geo = geo;
        this.storage = storage;
        this.aiClient = aiClient;
        this.auditService = auditService;
        this.accessPolicy = accessPolicy;
    }

    public record FileContent(byte[] bytes, String contentType, String originalName) {}

    public List<SpeciesResponse> listSpecies() {
        return speciesRepo.findAllByOrderByCommonNameAsc().stream()
                .map(s -> new SpeciesResponse(s.getId(), s.getScientificName(), s.getCommonName(),
                        s.getIucnStatus().name(), s.isThreatened(), s.getHabitatNotes(),
                        s.getConservationPriority(), observations.countBySpeciesId(s.getId())))
                .toList();
    }

    @Transactional
    public SpeciesResponse createSpecies(SpeciesRequest request) {
        if (speciesRepo.findByScientificNameIgnoreCase(request.scientificName()).isPresent()) {
            throw ApiException.conflict("A species with this scientific name already exists");
        }
        boolean threatened = switch (request.iucnStatus()) {
            case VU, EN, CR, EW, EX -> true;
            default -> false;
        };
        WildlifeSpecies species = WildlifeSpecies.builder()
                .scientificName(request.scientificName().trim())
                .commonName(request.commonName().trim())
                .iucnStatus(request.iucnStatus())
                .threatened(threatened)
                .habitatNotes(request.habitatNotes())
                .conservationPriority(request.conservationPriority())
                .build();
        speciesRepo.save(species);
        auditService.record("WILDLIFE_SPECIES", species.getId().toString(), "SPECIES_CREATED",
                "Registered species " + species.getCommonName(),
                Map.of("iucn", species.getIucnStatus().name(), "threatened", threatened));
        return new SpeciesResponse(species.getId(), species.getScientificName(), species.getCommonName(),
                species.getIucnStatus().name(), species.isThreatened(), species.getHabitatNotes(),
                species.getConservationPriority(), 0);
    }

    public List<ObservationResponse> listObservations(Boolean verified, UUID speciesId, Boolean threatenedOnly) {
        List<WildlifeObservation> list;
        if (speciesId != null) {
            list = observations.findBySpeciesIdOrderByObservedAtDesc(speciesId);
        } else if (Boolean.FALSE.equals(verified)) {
            list = observations.findByVerifiedFalseOrderByObservedAtDesc();
        } else {
            list = observations.findAllByOrderByObservedAtDesc();
        }
        return list.stream()
                .filter(o -> verified == null || o.isVerified() == verified)
                .filter(o -> threatenedOnly == null || o.getSpecies().isThreatened() == threatenedOnly)
                .map(this::toObservationResponse)
                .toList();
    }

    @Transactional
    public ObservationResponse createObservation(ObservationRequest request) {
        WildlifeSpecies species = speciesRepo.findById(request.speciesId())
                .orElseThrow(() -> ApiException.notFound("Species not found"));
        ObservationPoint point = null;
        if (request.observationPointId() != null) {
            point = points.findById(request.observationPointId())
                    .orElseThrow(() -> ApiException.notFound("Observation point not found"));
        }
        Point location;
        if (request.location() != null && !request.location().isNull()) {
            location = geo.parsePoint(request.location());
        } else if (point != null) {
            location = point.getLocation();
        } else {
            throw ApiException.badRequest("Provide either an observation point or a location");
        }
        WildlifeObservation observation = WildlifeObservation.builder()
                .species(species)
                .observationPoint(point)
                .location(location)
                .observedAt(request.observedAt() == null ? Instant.now() : request.observedAt())
                .count(request.count())
                .method(request.method())
                .confidence(request.confidence())
                .verified(false)
                .notes(request.notes())
                .observedBy(accessPolicy.currentUsername())
                .build();
        observations.save(observation);
        auditService.record("WILDLIFE_OBSERVATION", observation.getId().toString(), "OBSERVATION_CREATED",
                "Recorded " + observation.getCount() + " x " + species.getCommonName(),
                Map.of("method", observation.getMethod().name(), "threatened", species.isThreatened()));
        return toObservationResponse(observation);
    }

    @Transactional
    public ObservationResponse verifyObservation(UUID id, ObservationVerifyRequest request) {
        if (!accessPolicy.canVerify()) {
            throw ApiException.forbidden("You do not have permission to verify observations");
        }
        WildlifeObservation observation = observations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Observation not found"));
        boolean speciesChanged = false;
        if (request.correctedSpeciesId() != null) {
            WildlifeSpecies corrected = speciesRepo.findById(request.correctedSpeciesId())
                    .orElseThrow(() -> ApiException.notFound("Corrected species not found"));
            if (!corrected.getId().equals(observation.getSpecies().getId())) {
                observation.setSpecies(corrected);
                speciesChanged = true;
            }
        }
        observation.setVerified(request.verified());
        observation.setVerifiedBy(request.verified() ? accessPolicy.currentUsername() : null);
        observations.save(observation);
        auditService.record("WILDLIFE_OBSERVATION", observation.getId().toString(),
                request.verified() ? "OBSERVATION_VERIFIED" : "OBSERVATION_UNVERIFIED",
                (request.verified() ? "Verified" : "Un-verified") + " observation of "
                        + observation.getSpecies().getCommonName(),
                Map.of("speciesCorrected", speciesChanged, "note", request.note() == null ? "" : request.note()));
        return toObservationResponse(observation);
    }

    public List<CameraTrapResponse> listCameraTraps() {
        return cameras.findAllByOrderByNameAsc().stream().map(this::toCameraResponse).toList();
    }

    @Transactional
    public CameraTrapResponse createCameraTrap(CameraTrapRequest request) {
        ForestRegion forest = forests.findById(request.forestRegionId())
                .orElseThrow(() -> ApiException.notFound("Forest region not found"));
        CameraTrap trap = CameraTrap.builder()
                .name(request.name().trim())
                .location(geo.parsePoint(request.location()))
                .forestRegion(forest)
                .installedAt(request.installedAt() == null ? Instant.now() : request.installedAt())
                .active(true)
                .classificationStatus(ClassificationStatus.PENDING)
                .sensitive(request.sensitive())
                .build();
        cameras.save(trap);
        auditService.record("CAMERA_TRAP", trap.getId().toString(), "CAMERA_CREATED",
                "Installed camera trap " + trap.getName(), Map.of("sensitive", trap.isSensitive()));
        return toCameraResponse(trap);
    }

    @Transactional
    public WildlifeClassificationResponse classifyCameraImage(UUID id, MultipartFile file, Instant capturedAt) {
        CameraTrap trap = cameras.findById(id).orElseThrow(() -> ApiException.notFound("Camera trap not found"));
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception ex) {
            throw ApiException.badRequest("Unable to read uploaded image");
        }
        JsonNode result = aiClient.classifyWildlife(bytes, file.getOriginalFilename());
        String label = result.path("label").asText("unknown");
        double confidence = clamp(result.path("confidence").asDouble(0.0));
        List<Alternative> alternatives = new ArrayList<>();
        if (result.path("alternatives").isArray()) {
            for (JsonNode alt : result.path("alternatives")) {
                alternatives.add(new Alternative(alt.path("label").asText("unknown"),
                        clamp(alt.path("confidence").asDouble(0.0))));
            }
        }
        WildlifeSpecies matched = matchSpecies(label);
        StorageService.StoredFile stored = storage.saveImage(file, "camera-trap");
        trap.setImageKey(stored.key());
        trap.setImageContentType(stored.contentType());
        trap.setImageCapturedAt(capturedAt == null ? Instant.now() : capturedAt);
        trap.setClassifiedLabel(label);
        trap.setClassificationConfidence(confidence);
        trap.setClassifiedSpecies(matched);
        ClassificationStatus status = matched == null ? ClassificationStatus.NEEDS_REVIEW
                : (confidence >= 0.75 ? ClassificationStatus.AUTO_CLASSIFIED : ClassificationStatus.NEEDS_REVIEW);
        trap.setClassificationStatus(status);
        cameras.save(trap);

        ObservationResponse observationResponse = null;
        if (matched != null && confidence >= 0.6) {
            WildlifeObservation observation = WildlifeObservation.builder()
                    .species(matched)
                    .cameraTrap(trap)
                    .location(trap.getLocation())
                    .observedAt(trap.getImageCapturedAt())
                    .count(1)
                    .method(ObservationMethod.CAMERA_TRAP)
                    .confidence(confidence)
                    .verified(false)
                    .notes("AI-assisted camera-trap classification (label=" + label + ", confidence="
                            + String.format(Locale.ROOT, "%.2f", confidence) + "). Requires human verification.")
                    .observedBy(accessPolicy.currentUsername())
                    .build();
            observations.save(observation);
            observationResponse = toObservationResponse(observation);
        }
        auditService.record("CAMERA_TRAP", trap.getId().toString(), "CAMERA_CLASSIFIED",
                "Camera-trap image classified as " + label + " ("
                        + String.format(Locale.ROOT, "%.2f", confidence) + ")",
                Map.of("label", label, "confidence", confidence, "status", status.name(),
                        "matchedSpecies", matched == null ? "none" : matched.getCommonName()));
        return new WildlifeClassificationResponse(label, confidence, alternatives,
                result.path("model").asText("unknown"),
                result.path("limitation").asText("Model output is advisory and requires human verification."),
                toCameraResponse(trap), observationResponse);
    }

    @Transactional
    public CameraTrapResponse verifyCameraClassification(UUID id, CameraVerifyRequest request) {
        if (!accessPolicy.canVerify()) {
            throw ApiException.forbidden("You do not have permission to verify classifications");
        }
        CameraTrap trap = cameras.findById(id).orElseThrow(() -> ApiException.notFound("Camera trap not found"));
        WildlifeSpecies species = speciesRepo.findById(request.speciesId())
                .orElseThrow(() -> ApiException.notFound("Species not found"));
        trap.setClassifiedSpecies(species);
        trap.setClassificationConfidence(1.0);
        trap.setClassificationStatus(ClassificationStatus.VERIFIED);
        trap.setClassifiedLabel(species.getCommonName());
        cameras.save(trap);
        WildlifeObservation observation = observations.findFirstByCameraTrapIdOrderByObservedAtDesc(id).orElse(null);
        if (observation == null) {
            observation = WildlifeObservation.builder()
                    .species(species)
                    .cameraTrap(trap)
                    .location(trap.getLocation())
                    .observedAt(trap.getImageCapturedAt() == null ? Instant.now() : trap.getImageCapturedAt())
                    .count(1)
                    .method(ObservationMethod.CAMERA_TRAP)
                    .confidence(1.0)
                    .verified(true)
                    .verifiedBy(accessPolicy.currentUsername())
                    .notes("Human-verified camera-trap record. " + (request.note() == null ? "" : request.note()))
                    .observedBy(accessPolicy.currentUsername())
                    .build();
        } else {
            observation.setSpecies(species);
            observation.setVerified(true);
            observation.setVerifiedBy(accessPolicy.currentUsername());
            observation.setConfidence(1.0);
        }
        observations.save(observation);
        auditService.record("CAMERA_TRAP", trap.getId().toString(), "CAMERA_VERIFIED",
                "Camera-trap classification verified as " + species.getCommonName(),
                Map.of("note", request.note() == null ? "" : request.note()));
        return toCameraResponse(trap);
    }

    public FileContent cameraImageContent(UUID id) {
        CameraTrap trap = cameras.findById(id).orElseThrow(() -> ApiException.notFound("Camera trap not found"));
        if (trap.getImageKey() == null) throw ApiException.notFound("Camera trap has no image");
        boolean sensitive = trap.isSensitive()
                || (trap.getClassifiedSpecies() != null && trap.getClassifiedSpecies().isThreatened());
        if (sensitive && !accessPolicy.canViewSensitiveThreatened()) {
            throw ApiException.forbidden("This camera-trap image is protected because it may reveal a sensitive wildlife location");
        }
        return new FileContent(storage.read(trap.getImageKey()), trap.getImageContentType(), "camera-trap");
    }

    private WildlifeSpecies matchSpecies(String label) {
        if (label == null || label.isBlank() || label.equalsIgnoreCase("unknown")) return null;
        String norm = label.toLowerCase(Locale.ROOT);
        List<String> terms = new ArrayList<>();
        if (norm.contains("tiger")) terms.addAll(List.of("tiger"));
        if (norm.contains("leopard") || norm.contains("panther")) terms.addAll(List.of("leopard", "panther"));
        if (norm.contains("elephant")) terms.add("elephant");
        if (norm.contains("deer") || norm.contains("sambar") || norm.contains("chital")) terms.addAll(List.of("sambar", "deer"));
        if (norm.contains("monkey") || norm.contains("macaque")) terms.add("macaque");
        if (norm.contains("gaur") || norm.contains("bison")) terms.addAll(List.of("gaur", "bison"));
        if (norm.contains("bear")) terms.add("bear");
        if (norm.contains("cobra") || norm.contains("snake")) terms.addAll(List.of("cobra", "snake"));
        if (norm.contains("hornbill") || norm.contains("bird")) terms.addAll(List.of("hornbill", "bird"));
        if (norm.contains("tahr") || norm.contains("goat")) terms.add("tahr");
        if (norm.contains("boar") || norm.contains("pig")) terms.add("boar");
        if (norm.contains("peacock") || norm.contains("peafowl")) terms.addAll(List.of("peafowl", "peacock"));
        terms.add(norm);
        List<WildlifeSpecies> all = speciesRepo.findAllByOrderByCommonNameAsc();
        for (String term : terms) {
            String t = term.toLowerCase(Locale.ROOT);
            for (WildlifeSpecies s : all) {
                if (s.getCommonName().toLowerCase(Locale.ROOT).contains(t)
                        || s.getScientificName().toLowerCase(Locale.ROOT).contains(t)) {
                    return s;
                }
            }
        }
        return null;
    }

    private double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    public ObservationResponse toObservationResponse(WildlifeObservation o) {
        boolean obscure = o.getSpecies().isThreatened() && !accessPolicy.canViewSensitiveThreatened();
        JsonNode location = o.getLocation() == null ? null
                : geo.toJson(obscure ? accessPolicy.obscure(o.getLocation()) : o.getLocation());
        SpeciesSummary summary = new SpeciesSummary(o.getSpecies().getId(), o.getSpecies().getCommonName(),
                o.getSpecies().getScientificName(), o.getSpecies().getIucnStatus().name(), o.getSpecies().isThreatened());
        return new ObservationResponse(o.getId(), summary, o.getObservedAt(), o.getCount(), o.getMethod().name(),
                o.getConfidence(), o.isVerified(), o.getVerifiedBy(), o.getNotes(), o.getObservedBy(),
                location, obscure, o.getCreatedAt());
    }

    public CameraTrapResponse toCameraResponse(CameraTrap trap) {
        boolean sensitive = trap.isSensitive()
                || (trap.getClassifiedSpecies() != null && trap.getClassifiedSpecies().isThreatened());
        boolean obscure = sensitive && !accessPolicy.canViewSensitiveThreatened();
        JsonNode location = geo.toJson(obscure ? accessPolicy.obscure(trap.getLocation()) : trap.getLocation());
        SpeciesSummary classified = null;
        if (trap.getClassifiedSpecies() != null) {
            WildlifeSpecies s = trap.getClassifiedSpecies();
            classified = new SpeciesSummary(s.getId(), s.getCommonName(), s.getScientificName(),
                    s.getIucnStatus().name(), s.isThreatened());
        }
        return new CameraTrapResponse(trap.getId(), trap.getName(), trap.getForestRegion().getId(),
                trap.getForestRegion().getName(), trap.getInstalledAt(), trap.isActive(), location, obscure,
                sensitive, trap.getClassifiedLabel(), trap.getClassificationConfidence(),
                trap.getClassificationStatus() == null ? "PENDING" : trap.getClassificationStatus().name(),
                classified, trap.getImageKey() != null, trap.getImageCapturedAt(), trap.getUpdatedAt());
    }
}
