package com.wildforest.guardian.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.*;

@Entity
@Table(name = "field_operation")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FieldOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false, length = 30)
    private OperationType operationType;

    @Column(name = "scheduled_date", nullable = false)
    private Instant scheduledDate;

    @Column(name = "completed_date")
    private Instant completedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OperationStatus status;

    @Column(name = "assigned_team", length = 120)
    private String assignedTeam;

    @Column(name = "team_size")
    private Integer teamSize;

    @Column(name = "lead_name", length = 120)
    private String leadName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private ConservationZone zone;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = OperationStatus.SCHEDULED;
    }
}
