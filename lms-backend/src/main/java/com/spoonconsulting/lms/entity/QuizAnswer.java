package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Une réponse proposée (table answer)
@Getter
@Setter
@Entity
@Table(name = "answer")
public class QuizAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private QuizQuestion question;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(name = "is_correct", nullable = false)
    private Boolean correct;

    @Column(nullable = false)
    private Integer position;
}