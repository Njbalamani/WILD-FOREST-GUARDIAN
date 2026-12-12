package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Point;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "wildlife_observation")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WildlifeObservation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "species_id", nullable = false)
    private WildlifeSpecies species;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "observation_point_id")
    private ObservationPoint observationPoint;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "camera_trap_id")
    private CameraTrap cameraTrap;

    @Column(columnDefinition = "geometry(Point,4326)")
    private Point location;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(nullable = false)
    private Integer count;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ObservationMethod method;

    private Double confidence;

    @Column(nullable = false)
    private boolean verified;

    @Column(name = "verified_by", length = 120)
    private String verifiedBy;

    @Column(length = 2000)
    private String notes;

    @Column(name = "observed_by", nullable = false, length = 120)
    private String observedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (observedAt == null) observedAt = Instant.now();
    }
}
