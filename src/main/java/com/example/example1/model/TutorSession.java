package com.example.example1.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tutor_sessions")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TutorSession extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    @ToString.Exclude
    private Person student;

    private String subject;
    private String topic;

    @Enumerated(EnumType.STRING)
    private SessionType sessionType;

    private Integer score;

    @Builder.Default
    private int totalQuestions = 0;

    public enum SessionType {
        EXPLANATION, QUIZ, STUDY_PLAN
    }
}
