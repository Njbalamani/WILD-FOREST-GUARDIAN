package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.service.ForestService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ForestController {
    private final ForestService forestService;

    public ForestController(ForestService forestService) {
        this.forestService = forestService;
    }

    @GetMapping("/forests")
    public List<ForestResponse> forests() {
        return forestService.listForests();
    }

    @GetMapping("/forests/{id}")
    public ForestResponse forest(@PathVariable UUID id) {
        return forestService.getForest(id);
    }

    @PostMapping("/forests")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public ForestResponse createForest(@Valid @RequestBody ForestRequest request) {
        return forestService.createForest(request);
    }

    @PutMapping("/forests/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public ForestResponse updateForest(@PathVariable UUID id, @Valid @RequestBody ForestRequest request) {
        return forestService.updateForest(id, request);
    }

    @GetMapping("/zones")
    public List<ZoneResponse> zones(@RequestParam(required = false) UUID forestId) {
        return forestService.listZones(forestId);
    }

    @PostMapping("/zones")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public ZoneResponse createZone(@Valid @RequestBody ZoneRequest request) {
        return forestService.createZone(request);
    }

    @PutMapping("/zones/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public ZoneResponse updateZone(@PathVariable UUID id, @Valid @RequestBody ZoneRequest request) {
        return forestService.updateZone(id, request);
    }

    @GetMapping("/observation-points")
    public List<ObservationPointResponse> points(@RequestParam(required = false) UUID forestId) {
        return forestService.listPoints(forestId);
    }

    @PostMapping("/observation-points")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER')")
    public ObservationPointResponse createPoint(@Valid @RequestBody ObservationPointRequest request) {
        return forestService.createPoint(request);
    }
}
