package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.*;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Service
public class IncidentService {
    private static final Map<IncidentStatus, Set<IncidentStatus>> TRANSITIONS = Map.of(
            IncidentStatus.REPORTED, EnumSet.of(IncidentStatus.TRIAGED, IncidentStatus.INVESTIGATING, IncidentStatus.CLOSED),
            IncidentStatus.TRIAGED, EnumSet.of(IncidentStatus.INVESTIGATING, IncidentStatus.ESCALATED, IncidentStatus.CLOSED),
            IncidentStatus.INVESTIGATING, EnumSet.of(IncidentStatus.ESCALATED, IncidentStatus.RESOLVED, IncidentStatus.CLOSED),
            IncidentStatus.ESCALATED, EnumSet.of(IncidentStatus.INVESTIGATING, IncidentStatus.RESOLVED, IncidentStatus.CLOSED),
            IncidentStatus.RESOLVED, EnumSet.of(IncidentStatus.CLOSED, IncidentStatus.INVESTIGATING),
            IncidentStatus.CLOSED, EnumSet.noneOf(IncidentStatus.class));

    private final ConservationIncidentRepository incidents;
    private final IncidentEvidenceRepository evidence;
    private final InvestigationNoteRepository notes;
    private final ConservationZoneRepository zones;
    private final GeoJsonUtil geo;
    private final StorageService storage;
    private final AuditService auditService;
    private final AccessPolicy accessPolicy;

    public IncidentService(ConservationIncidentRepository incidents, IncidentEvidenceRepository evidence,
                           InvestigationNoteRepository notes, ConservationZoneRepository zones, GeoJsonUtil geo,
                           StorageService storage, AuditService auditService, AccessPolicy accessPolicy) {
        this.incidents = incidents;
        this.evidence = evidence;
        this.notes = notes;
        this.zones = zones;
        this.geo = geo;
        this.storage = storage;
        this.auditService = auditService;
        this.accessPolicy = accessPolicy;
    }

    public record FileContent(byte[] bytes, String contentType, String originalName) {}

    public List<IncidentResponse> list(IncidentStatus status) {
        List<ConservationIncident> list = status == null ? incidents.findAllByOrderByReportedAtDesc()
                : incidents.findByStatusInOrderByReportedAtDesc(List.of(status));
        return list.stream().filter(accessPolicy::canViewIncident).map(this::toResponse).toList();
    }

    public IncidentResponse get(UUID id) {
        ConservationIncident incident = requireVisible(id);
        return toResponse(incident);
    }

    @Transactional
    public IncidentResponse create(IncidentRequest request) {
        ConservationZone zone = null;
        if (request.zoneId() != null) {
            zone = zones.findById(request.zoneId()).orElseThrow(() -> ApiException.notFound("Zone not found"));
        }
        Point location = null;
        if (request.location() != null && !request.location().isNull()) {
            location = geo.parsePoint(request.location());
        }
        ConservationIncident incident = ConservationIncident.builder()
                .referenceCode(generateReference())
                .category(request.category())
                .title(request.title().trim())
                .description(request.description())
                .severity(request.severity())
                .status(IncidentStatus.REPORTED)
                .reportedBy(accessPolicy.currentUsername())
                .location(location)
                .zone(zone)
                .reportedAt(request.reportedAt() == null ? Instant.now() : request.reportedAt())
                .confidential(request.confidential())
                .build();
        incidents.save(incident);
        auditService.record("CONSERVATION_INCIDENT", incident.getId().toString(), "INCIDENT_REPORTED",
                "Reported conservation incident " + incident.getReferenceCode() + " (" + incident.getCategory() + ")",
                Map.of("severity", incident.getSeverity().name(), "confidential", incident.isConfidential(),
                        "category", incident.getCategory().name()));
        return toResponse(incident);
    }

    @Transactional
    public IncidentResponse update(UUID id, IncidentUpdateRequest request) {
        ConservationIncident incident = requireVisible(id);
        List<String> changes = new ArrayList<>();
        if (request.assignedTo() != null && !request.assignedTo().isBlank()
                && !request.assignedTo().equals(incident.getAssignedTo())) {
            changes.add("assignedTo " + incident.getAssignedTo() + " -> " + request.assignedTo());
            incident.setAssignedTo(request.assignedTo().trim());
        }
        if (request.severity() != null && request.severity() != incident.getSeverity()) {
            changes.add("severity " + incident.getSeverity() + " -> " + request.severity());
            incident.setSeverity(request.severity());
        }
        if (request.status() != null && request.status() != incident.getStatus()) {
            Set<IncidentStatus> allowed = TRANSITIONS.getOrDefault(incident.getStatus(), Set.of());
            if (!allowed.contains(request.status())) {
                throw ApiException.conflict("Invalid incident transition " + incident.getStatus() + " -> " + request.status());
            }
            changes.add("status " + incident.getStatus() + " -> " + request.status());
            incident.setStatus(request.status());
            if (request.status() == IncidentStatus.RESOLVED || request.status() == IncidentStatus.CLOSED) {
                incident.setResolvedAt(Instant.now());
            } else {
                incident.setResolvedAt(null);
            }
        }
        if (request.resolutionNotes() != null) {
            incident.setResolutionNotes(request.resolutionNotes());
            changes.add("resolution notes updated");
        }
        incidents.save(incident);
        if (!changes.isEmpty()) {
            auditService.record("CONSERVATION_INCIDENT", incident.getId().toString(), "INCIDENT_UPDATED",
                    "Updated incident " + incident.getReferenceCode() + ": " + String.join("; ", changes), null);
        }
        return toResponse(incident);
    }

    public List<NoteResponse> listNotes(UUID incidentId) {
        requireVisible(incidentId);
        return notes.findByIncidentIdOrderByCreatedAtDesc(incidentId).stream()
                .map(n -> new NoteResponse(n.getId(), n.getNote(), n.getAuthor(), n.getCreatedAt())).toList();
    }

    @Transactional
    public NoteResponse addNote(UUID incidentId, NoteRequest request) {
        ConservationIncident incident = requireVisible(incidentId);
        InvestigationNote note = InvestigationNote.builder()
                .incident(incident)
                .note(request.note())
                .author(accessPolicy.currentUsername())
                .build();
        notes.save(note);
        auditService.record("CONSERVATION_INCIDENT", incident.getId().toString(), "INVESTIGATION_NOTE_ADDED",
                "Added investigation note to " + incident.getReferenceCode(), null);
        return new NoteResponse(note.getId(), note.getNote(), note.getAuthor(), note.getCreatedAt());
    }

    public List<EvidenceResponse> listEvidence(UUID incidentId) {
        requireVisible(incidentId);
        return evidence.findByIncidentIdOrderByUploadedAtDesc(incidentId).stream()
                .map(e -> new EvidenceResponse(e.getId(), e.getOriginalName(), e.getContentType(), e.getSizeBytes(),
                        e.getChecksumSha256(), e.getDescription(), e.getUploadedBy(), e.getUploadedAt(), true))
                .toList();
    }

    @Transactional
    public EvidenceResponse uploadEvidence(UUID incidentId, MultipartFile file, String description) {
        ConservationIncident incident = requireVisible(incidentId);
        var stored = storage.saveEvidence(file, "evidence");
        IncidentEvidence ev = IncidentEvidence.builder()
                .incident(incident)
                .fileKey(stored.key())
                .originalName(stored.originalName())
                .contentType(stored.contentType())
                .sizeBytes(stored.size())
                .checksumSha256(stored.sha256())
                .description(description)
                .uploadedBy(accessPolicy.currentUsername())
                .build();
        evidence.save(ev);
        auditService.record("CONSERVATION_INCIDENT", incident.getId().toString(), "EVIDENCE_UPLOADED",
                "Uploaded evidence to " + incident.getReferenceCode(),
                Map.of("sha256", stored.sha256(), "contentType", stored.contentType()));
        return new EvidenceResponse(ev.getId(), ev.getOriginalName(), ev.getContentType(), ev.getSizeBytes(),
                ev.getChecksumSha256(), ev.getDescription(), ev.getUploadedBy(), ev.getUploadedAt(), true);
    }

    public FileContent evidenceContent(UUID evidenceId) {
        IncidentEvidence ev = evidence.findById(evidenceId)
                .orElseThrow(() -> ApiException.notFound("Evidence not found"));
        requireVisible(ev.getIncident().getId());
        return new FileContent(storage.read(ev.getFileKey()), ev.getContentType(), ev.getOriginalName());
    }

    private ConservationIncident requireVisible(UUID id) {
        ConservationIncident incident = incidents.findById(id)
                .orElseThrow(() -> ApiException.notFound("Incident not found"));
        if (!accessPolicy.canViewIncident(incident)) {
            throw ApiException.forbidden("This confidential incident is restricted");
        }
        return incident;
    }

    private String generateReference() {
        return "WFG-INC-" + java.time.Year.now() + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private IncidentResponse toResponse(ConservationIncident incident) {
        boolean privileged = Optional.ofNullable(accessPolicy.currentRole())
                .map(r -> r == Role.ADMIN || r == Role.CONSERVATION_OFFICER || r == Role.AUDITOR)
                .orElse(false);
        boolean obscure = incident.isConfidential() && !privileged;
        var location = incident.getLocation() == null ? null
                : geo.toJson(obscure ? accessPolicy.obscure(incident.getLocation()) : incident.getLocation());
        return new IncidentResponse(incident.getId(), incident.getReferenceCode(), incident.getCategory().name(),
                incident.getTitle(), incident.getDescription(), incident.getSeverity().name(), incident.getStatus().name(),
                incident.getReportedBy(), incident.getAssignedTo(),
                incident.getZone() == null ? null : incident.getZone().getId(),
                incident.getZone() == null ? null : incident.getZone().getName(), location, obscure,
                incident.getReportedAt(), incident.getResolvedAt(), incident.getResolutionNotes(), incident.isConfidential(),
                incident.getCreatedAt(), incident.getUpdatedAt(), notes.countByIncidentId(incident.getId()),
                evidence.countByIncidentId(incident.getId()));
    }
}
