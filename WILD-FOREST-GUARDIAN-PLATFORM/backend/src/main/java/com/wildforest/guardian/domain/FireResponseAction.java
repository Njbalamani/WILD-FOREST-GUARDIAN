package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fire_response_action")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FireResponseAction {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private FireRiskAssessment assessment;

    @Column(nullable = false, length = 500)
    private String action;

    @Column(length = 2000)
    private String notes;

    @Column(name = "performed_by", nullable = false, length = 120)
    private String performedBy;

    @Column(name = "performed_at", nullable = false)
    private Instant performedAt;

    @Column(name = "action_status", nullable = false, length = 40)
    private String actionStatus;

    @PrePersist
    void onCreate() {
        if (performedAt == null) performedAt = Instant.now();
    }
}
