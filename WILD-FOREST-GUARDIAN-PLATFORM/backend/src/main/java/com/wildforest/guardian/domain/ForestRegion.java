package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.MultiPolygon;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "forest_region")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ForestRegion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 160)
    private String name;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "region_type", nullable = false, length = 40)
    private RegionType regionType;

    @Column(name = "area_hectares")
    private Double areaHectares;

    @Column(columnDefinition = "geometry(MultiPolygon,4326)", nullable = false)
    private MultiPolygon geometry;

    @Column(name = "data_source", nullable = false, length = 40)
    private String dataSource;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        updatedAt = Instant.now();
        if (dataSource == null) dataSource = "MANUAL";
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
