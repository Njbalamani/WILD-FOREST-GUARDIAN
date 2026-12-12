package com.wildforest.guardian.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.wildforest.guardian.domain.Enums.*;

@RestController
@RequestMapping("/api/meta")
public class MetaController {

    @GetMapping("/enums")
    public Map<String, List<String>> enums() {
        Map<String, List<String>> values = new LinkedHashMap<>();
        values.put("roles", names(Role.values()));
        values.put("regionTypes", names(RegionType.values()));
        values.put("zoneTypes", names(ZoneType.values()));
        values.put("sourceTypes", names(SourceType.values()));
        values.put("surveyStatuses", names(SurveyStatus.values()));
        values.put("changeTypes", names(ChangeType.values()));
        values.put("severities", names(Severity.values()));
        values.put("reviewStatuses", names(ReviewStatus.values()));
        values.put("iucnStatuses", names(IucnStatus.values()));
        values.put("observationMethods", names(ObservationMethod.values()));
        values.put("classificationStatuses", names(ClassificationStatus.values()));
        values.put("riskLevels", names(RiskLevel.values()));
        values.put("fireWorkflowStatuses", names(FireWorkflowStatus.values()));
        values.put("metricTypes", names(MetricType.values()));
        values.put("projectStatuses", names(ProjectStatus.values()));
        values.put("activityTypes", names(ActivityType.values()));
        values.put("operationTypes", names(OperationType.values()));
        values.put("operationStatuses", names(OperationStatus.values()));
        values.put("incidentCategories", names(IncidentCategory.values()));
        values.put("incidentStatuses", names(IncidentStatus.values()));
        return values;
    }

    private List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
