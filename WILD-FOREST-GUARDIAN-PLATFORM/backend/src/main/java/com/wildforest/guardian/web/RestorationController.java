package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.service.RestorationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class RestorationController {
    private final RestorationService restorationService;

    public RestorationController(RestorationService restorationService) {
        this.restorationService = restorationService;
    }

    @GetMapping("/restoration/projects")
    public List<ProjectResponse> projects() {
        return restorationService.listProjects();
    }

    @GetMapping("/restoration/projects/{id}")
    public ProjectResponse project(@PathVariable UUID id) {
        return restorationService.getProject(id);
    }

    @PostMapping("/restoration/projects")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public ProjectResponse createProject(@Valid @RequestBody ProjectRequest request) {
        return restorationService.createProject(request);
    }

    @GetMapping("/restoration/projects/{id}/activities")
    public List<ActivityResponse> activities(@PathVariable UUID id) {
        return restorationService.listActivities(id);
    }

    @PostMapping("/restoration/projects/{id}/activities")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public ActivityResponse addActivity(@PathVariable UUID id, @Valid @RequestBody ActivityRequest request) {
        return restorationService.addActivity(id, request);
    }

    @PostMapping(value = "/restoration/activities/{activityId}/evidence",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public ActivityResponse uploadActivityEvidence(@PathVariable UUID activityId,
                                                   @RequestPart("file") MultipartFile file) {
        return restorationService.uploadEvidence(activityId, file);
    }

    @GetMapping("/restoration/activities/{activityId}/evidence")
    public ResponseEntity<byte[]> activityEvidence(@PathVariable UUID activityId) {
        var content = restorationService.activityEvidence(activityId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
                .body(content.bytes());
    }

    @GetMapping("/field-operations")
    public List<FieldOperationResponse> operations() {
        return restorationService.listOperations();
    }

    @PostMapping("/field-operations")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER')")
    public FieldOperationResponse createOperation(@Valid @RequestBody FieldOperationRequest request) {
        return restorationService.createOperation(request);
    }
}
