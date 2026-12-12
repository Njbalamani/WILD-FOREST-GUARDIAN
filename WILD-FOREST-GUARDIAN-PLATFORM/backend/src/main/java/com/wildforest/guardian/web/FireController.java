package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.service.FireService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.FireWorkflowStatus;

@RestController
@RequestMapping("/api/fire-risk")
public class FireController {
    private final FireService fireService;

    public FireController(FireService fireService) {
        this.fireService = fireService;
    }

    @GetMapping
    public List<FireAssessmentResponse> list(@RequestParam(required = false) FireWorkflowStatus status) {
        return fireService.list(status);
    }

    @GetMapping("/{id}")
    public FireAssessmentResponse get(@PathVariable UUID id) {
        return fireService.get(id);
    }

    @PostMapping("/estimate")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public FireAssessmentResponse estimate(@Valid @RequestBody FireEstimateRequest request) {
        return fireService.estimate(request);
    }

    @GetMapping("/{id}/actions")
    public List<FireActionResponse> actions(@PathVariable UUID id) {
        return fireService.listActions(id);
    }

    @PostMapping("/{id}/actions")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public FireActionResponse addAction(@PathVariable UUID id, @Valid @RequestBody FireActionRequest request) {
        return fireService.addAction(id, request);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public FireAssessmentResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody FireStatusRequest request) {
        return fireService.updateStatus(id, request);
    }
}
