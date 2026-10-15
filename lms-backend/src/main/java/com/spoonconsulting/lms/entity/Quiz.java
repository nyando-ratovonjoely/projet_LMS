package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Le quiz d'une formation (table quiz) : un seul par formation
@Getter
@Setter
@Entity
@Table(name = "quiz")
public class Quiz extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "training_id", nullable = false, unique = true)
    private Long trainingId;

    @Column(name = "number_of_questions")
    private Integer numberOfQuestions;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    // Date de la génération par l'IA
    @Column(name = "generated_at")
    private Instant generatedAt;

    // Questions du quiz, dans l'ordre
    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<QuizQuestion> questions = new ArrayList<>();
}