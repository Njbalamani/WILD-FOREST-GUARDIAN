package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.IncidentStatus;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {
    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    public List<IncidentResponse> list(@RequestParam(required = false) IncidentStatus status) {
        return incidentService.list(status);
    }

    @GetMapping("/{id}")
    public IncidentResponse get(@PathVariable UUID id) {
        return incidentService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER')")
    public IncidentResponse create(@Valid @RequestBody IncidentRequest request) {
        return incidentService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public IncidentResponse update(@PathVariable UUID id, @Valid @RequestBody IncidentUpdateRequest request) {
        return incidentService.update(id, request);
    }

    @GetMapping("/{id}/notes")
    public List<NoteResponse> notes(@PathVariable UUID id) {
        return incidentService.listNotes(id);
    }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER')")
    public NoteResponse addNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        return incidentService.addNote(id, request);
    }

    @GetMapping("/{id}/evidence")
    public List<EvidenceResponse> evidence(@PathVariable UUID id) {
        return incidentService.listEvidence(id);
    }

    @PostMapping(value = "/{id}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER')")
    public EvidenceResponse uploadEvidence(@PathVariable UUID id,
                                           @RequestPart("file") MultipartFile file,
                                           @RequestParam(required = false) String description) {
        return incidentService.uploadEvidence(id, file, description);
    }

    @GetMapping("/evidence/{evidenceId}/content")
    public ResponseEntity<byte[]> evidenceContent(@PathVariable UUID evidenceId) {
        var content = incidentService.evidenceContent(evidenceId);
        if (content == null) {
            throw ApiException.notFound("Evidence content not found");
        }
        String original = content.originalName() == null ? "evidence"
                : content.originalName().replaceAll("[^A-Za-z0-9._-]", "_");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + original + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
                .body(content.bytes());
    }
}
