package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.MultiPolygon;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "drone_survey")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DroneSurvey {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "drone_id", length = 100)
    private String droneId;

    @Column(length = 120)
    private String pilot;

    @Column(name = "survey_date", nullable = false)
    private Instant surveyDate;

    @Column(name = "flight_altitude_m")
    private Double flightAltitudeM;

    @Column(name = "area_covered_ha")
    private Double areaCoveredHa;

    @Column(columnDefinition = "geometry(MultiPolygon,4326)", nullable = false)
    private MultiPolygon footprint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SurveyStatus status;

    @Column(length = 2000)
    private String notes;

    @Column(name = "storage_key", length = 400)
    private String storageKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = SurveyStatus.PLANNED;
    }
}
