package com.wildforest.guardian.web;

import com.wildforest.guardian.dto.ApiDtos.BiodiversityTrendResponse;
import com.wildforest.guardian.dto.ApiDtos.EcologySummaryResponse;
import com.wildforest.guardian.service.EcologyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ecology")
public class EcologyController {
    private final EcologyService ecologyService;

    public EcologyController(EcologyService ecologyService) {
        this.ecologyService = ecologyService;
    }

    @GetMapping("/summary")
    public EcologySummaryResponse summary() {
        return ecologyService.summary();
    }

    @GetMapping("/biodiversity-trend")
    public BiodiversityTrendResponse biodiversityTrend() {
        return ecologyService.biodiversityTrend();
    }
}
