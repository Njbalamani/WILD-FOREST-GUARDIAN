package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.MultiPolygon;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "restoration_project")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RestorationProject {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "forest_region_id", nullable = false)
    private ForestRegion forestRegion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private ConservationZone zone;

    @Column(name = "start_date", nullable = false)
    private Instant startDate;

    @Column(name = "end_date")
    private Instant endDate;

    @Column(name = "target_area_ha", nullable = false)
    private Double targetAreaHa;

    @Column(name = "area_planted_ha")
    private Double areaPlantedHa;

    @Column(name = "species_planted", length = 1000)
    private String speciesPlanted;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectStatus status;

    @Column(name = "lead_name", length = 120)
    private String leadName;

    @Column(name = "target_survival_rate")
    private Double targetSurvivalRate;

    @Column(name = "current_survival_rate")
    private Double currentSurvivalRate;

    @Column(length = 2000)
    private String description;

    @Column(columnDefinition = "geometry(MultiPolygon,4326)")
    private MultiPolygon geometry;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) status = ProjectStatus.PLANNED;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
