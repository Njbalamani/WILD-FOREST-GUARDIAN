package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.service.BiodiversityService;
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

@RestController
@RequestMapping("/api")
public class BiodiversityController {
    private final BiodiversityService biodiversityService;

    public BiodiversityController(BiodiversityService biodiversityService) {
        this.biodiversityService = biodiversityService;
    }

    @GetMapping("/species")
    public List<SpeciesResponse> species() {
        return biodiversityService.listSpecies();
    }

    @PostMapping("/species")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public SpeciesResponse createSpecies(@Valid @RequestBody SpeciesRequest request) {
        return biodiversityService.createSpecies(request);
    }

    @GetMapping("/observations")
    public List<ObservationResponse> observations(@RequestParam(required = false) Boolean verified,
                                                  @RequestParam(required = false) UUID speciesId,
                                                  @RequestParam(required = false) Boolean threatenedOnly) {
        return biodiversityService.listObservations(verified, speciesId, threatenedOnly);
    }

    @PostMapping("/observations")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public ObservationResponse createObservation(@Valid @RequestBody ObservationRequest request) {
        return biodiversityService.createObservation(request);
    }

    @PostMapping("/observations/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public ObservationResponse verifyObservation(@PathVariable UUID id,
                                                 @Valid @RequestBody ObservationVerifyRequest request) {
        return biodiversityService.verifyObservation(id, request);
    }

    @GetMapping("/camera-traps")
    public List<CameraTrapResponse> cameraTraps() {
        return biodiversityService.listCameraTraps();
    }

    @PostMapping("/camera-traps")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER')")
    public CameraTrapResponse createCameraTrap(@Valid @RequestBody CameraTrapRequest request) {
        return biodiversityService.createCameraTrap(request);
    }

    @PostMapping(value = "/camera-traps/{id}/classify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER')")
    public WildlifeClassificationResponse classify(@PathVariable UUID id,
                                                   @RequestPart("file") MultipartFile file,
                                                   @RequestParam(required = false)
                                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant capturedAt) {
        return biodiversityService.classifyCameraImage(id, file, capturedAt);
    }

    @PostMapping("/camera-traps/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN','CONSERVATION_OFFICER','RESEARCHER')")
    public CameraTrapResponse verifyCamera(@PathVariable UUID id, @Valid @RequestBody CameraVerifyRequest request) {
        return biodiversityService.verifyCameraClassification(id, request);
    }

    @GetMapping("/camera-traps/{id}/image")
    public ResponseEntity<byte[]> cameraImage(@PathVariable UUID id) {
        var content = biodiversityService.cameraImageContent(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
                .body(content.bytes());
    }
}
