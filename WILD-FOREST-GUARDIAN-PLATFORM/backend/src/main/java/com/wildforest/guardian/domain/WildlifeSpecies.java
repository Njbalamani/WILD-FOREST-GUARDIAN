package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "wildlife_species")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WildlifeSpecies {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scientific_name", nullable = false, unique = true, length = 160)
    private String scientificName;

    @Column(name = "common_name", nullable = false, length = 160)
    private String commonName;

    @Enumerated(EnumType.STRING)
    @Column(name = "iucn_status", nullable = false, length = 10)
    private IucnStatus iucnStatus;

    @Column(nullable = false)
    private boolean threatened;

    @Column(name = "habitat_notes", length = 2000)
    private String habitatNotes;

    @Column(name = "conservation_priority", length = 60)
    private String conservationPriority;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
