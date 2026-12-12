package com.wildforest.guardian.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.service.SatelliteService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.ReviewStatus;
import static com.wildforest.guardian.domain.Enums.SourceType;

@RestController
@RequestMapping("/api/satellite")
public class SatelliteController {
    private final SatelliteService satelliteService;
    private final ObjectMapper objectMapper;

    public SatelliteController(SatelliteService satelliteService, ObjectMapper objectMapper) {
        this.satelliteService = satelliteService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/images")
    public List<ImageResponse> images() {
        return satelliteService.listImages();
    }

    @GetMapping("/images/{id}")
    public ImageResponse image(@PathVariable UUID id) {
        return satelliteService.getImage(id);
    }

    @GetMapping("/images/{id}/content")
    public ResponseEntity<byte[]> imageContent(@PathVariable UUID id) {
        var content = satelliteService.content(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
                .body(content.bytes());
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public ImageResponse upload(@RequestPart("file") MultipartFile file,
                                @RequestParam String title,
                                @RequestParam SourceType sourceType,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant captureDate,
                                @RequestParam(required = false) Double cloudCoverPct,
                                @RequestParam(required = false) String sensor,
                                @RequestParam String footprint) throws Exception {
        JsonNode geometry = objectMapper.readTree(footprint);
        return satelliteService.upload(file, title, sourceType, captureDate, cloudCoverPct, sensor, geometry);
    }

    @PostMapping("/changes/analyze")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public ChangeResponse analyze(@Valid @RequestBody ChangeAnalyzeRequest request) {
        return satelliteService.analyze(request);
    }

    @GetMapping("/changes")
    public List<ChangeResponse> changes(@RequestParam(required = false) ReviewStatus status) {
        return satelliteService.listChanges(status);
    }

    @PostMapping("/changes/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public ChangeResponse review(@PathVariable UUID id, @Valid @RequestBody ChangeReviewRequest request) {
        return satelliteService.review(id, request);
    }

    @GetMapping("/drone-surveys")
    public List<DroneSurveyResponse> surveys() {
        return satelliteService.listSurveys();
    }

    @PostMapping("/drone-surveys")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public DroneSurveyResponse createSurvey(@Valid @RequestBody DroneSurveyRequest request) {
        return satelliteService.createSurvey(request);
    }
}
