package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "fire_risk_assessment")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FireRiskAssessment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private ConservationZone zone;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(name = "risk_score", nullable = false)
    private Double riskScore;

    @Column(name = "temperature_c")
    private Double temperatureC;

    @Column(name = "humidity_pct")
    private Double humidityPct;

    @Column(name = "wind_speed_kph")
    private Double windSpeedKph;

    @Column(name = "vegetation_moisture_pct")
    private Double vegetationMoisturePct;

    @Column(name = "drought_index")
    private Double droughtIndex;

    @Column(name = "factors_json", length = 8000)
    private String factorsJson;

    @Column(length = 4000)
    private String recommendations;

    @Column(name = "model_source", nullable = false, length = 60)
    private String modelSource;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FireWorkflowStatus status;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (assessedAt == null) assessedAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) status = FireWorkflowStatus.OPEN;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
