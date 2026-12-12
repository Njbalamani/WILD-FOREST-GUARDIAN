package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.MapFeatureCollection;
import com.wildforest.guardian.service.MapService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/map")
public class MapController {
    private final MapService mapService;

    public MapController(MapService mapService) {
        this.mapService = mapService;
    }

    @GetMapping("/features")
    public MapFeatureCollection features(@RequestParam(required = false) String layers) {
        Set<String> requested = new LinkedHashSet<>();
        if (layers != null && !layers.isBlank()) {
            requested = Arrays.stream(layers.split(","))
                    .map(String::trim)
                    .filter(MapService.LAYERS::contains)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        return mapService.features(requested);
    }
}
