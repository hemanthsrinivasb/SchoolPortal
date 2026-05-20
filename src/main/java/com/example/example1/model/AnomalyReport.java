package com.example.example1.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "anomaly_reports")
@Data
@EqualsAndHashCode(callSuper = false)
public class AnomalyReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnomalyType anomalyType;

    @Column(nullable = false)
    private String subjectEntity;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(columnDefinition = "TEXT")
    private String aiExplanation;

    @Column(nullable = false)
    private boolean resolved = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public enum AnomalyType {
        GRADE_DROP, ATTENDANCE_FRAUD, GRADING_OUTLIER, EXAM_SIMILARITY
    }

    public enum Severity {
        LOW, MEDIUM, HIGH
    }
}
