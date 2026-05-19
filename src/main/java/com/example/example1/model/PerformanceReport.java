package com.example.example1.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "performance_reports")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    @ToString.Exclude
    private Person student;

    private Double predictedGpa;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    @Column(columnDefinition = "TEXT")
    private String reportJson;

    public enum RiskLevel { LOW, MEDIUM, HIGH, CRITICAL }
}
