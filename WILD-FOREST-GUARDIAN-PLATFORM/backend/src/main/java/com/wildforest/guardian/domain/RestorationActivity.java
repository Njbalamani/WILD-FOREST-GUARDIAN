package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "restoration_activity")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RestorationActivity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private RestorationProject project;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private ActivityType activityType;

    @Column(name = "performed_at", nullable = false)
    private Instant performedAt;

    @Column(length = 120)
    private String team;

    @Column(name = "seedlings_planted")
    private Integer seedlingsPlanted;

    @Column(name = "survival_count")
    private Integer survivalCount;

    @Column(length = 2000)
    private String notes;

    @Column(name = "evidence_key", length = 400)
    private String evidenceKey;

    @Column(name = "evidence_content_type", length = 80)
    private String evidenceContentType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (performedAt == null) performedAt = Instant.now();
    }
}
