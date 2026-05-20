package com.example.example1.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "campus_interventions")
@Data
@EqualsAndHashCode(callSuper = false)
public class CampusIntervention extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Person student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterventionType interventionType;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String triggerReason;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String aiMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterventionStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) this.status = InterventionStatus.SENT;
    }

    public enum InterventionType {
        LOW_ATTENDANCE, FAILING_GRADE, MISSING_ASSIGNMENTS, COMBINED
    }

    public enum InterventionStatus {
        SENT, ACKNOWLEDGED, RESOLVED
    }
}
