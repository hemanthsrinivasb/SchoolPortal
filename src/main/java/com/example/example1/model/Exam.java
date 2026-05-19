package com.example.example1.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "exams")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    @ToString.Exclude
    private Course course;

    private String title;

    @Enumerated(EnumType.STRING)
    private ExamType examType;

    private int durationMinutes;
    private int totalMarks;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ExamStatus status = ExamStatus.DRAFT;

    private LocalDateTime scheduledAt;

    public enum ExamType   { MCQ, SHORT_ANSWER, MIXED }
    public enum ExamStatus { DRAFT, PUBLISHED, CLOSED }
}
