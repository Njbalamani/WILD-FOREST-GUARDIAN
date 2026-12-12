package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.EnvironmentalMetric;
import com.wildforest.guardian.domain.Enums.MetricType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnvironmentalMetricRepository extends JpaRepository<EnvironmentalMetric, UUID> {
    List<EnvironmentalMetric> findByZoneIdAndMetricTypeOrderByRecordedAtAsc(UUID zoneId, MetricType metricType);
    List<EnvironmentalMetric> findByMetricTypeOrderByRecordedAtAsc(MetricType metricType);
    List<EnvironmentalMetric> findByZoneIdOrderByRecordedAtDesc(UUID zoneId);
    Optional<EnvironmentalMetric> findTopByZoneIdAndMetricTypeOrderByRecordedAtDesc(UUID zoneId, MetricType metricType);
    List<EnvironmentalMetric> findTop200ByMetricTypeOrderByRecordedAtAsc(MetricType metricType);
}
