package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Point;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "camera_trap")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CameraTrap {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(columnDefinition = "geometry(Point,4326)", nullable = false)
    private Point location;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "forest_region_id", nullable = false)
    private ForestRegion forestRegion;

    @Column(name = "installed_at")
    private Instant installedAt;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "image_key", length = 400)
    private String imageKey;

    @Column(name = "image_content_type", length = 80)
    private String imageContentType;

    @Column(name = "image_captured_at")
    private Instant imageCapturedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classified_species_id")
    private WildlifeSpecies classifiedSpecies;

    @Column(name = "classification_confidence")
    private Double classificationConfidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "classification_status", nullable = false, length = 30)
    private ClassificationStatus classificationStatus;

    @Column(name = "classified_label", length = 120)
    private String classifiedLabel;

    @Column(nullable = false)
    private boolean sensitive;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
        if (classificationStatus == null) classificationStatus = ClassificationStatus.PENDING;
    }
}
