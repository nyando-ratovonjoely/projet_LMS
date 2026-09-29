package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// Une leçon d'un module (table lesson)
@Getter
@Setter
@Entity
@Table(name = "lesson")
public class Lesson extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private TrainingModule module;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private Integer position;

    @Column(name = "lesson_type_id", nullable = false)
    private Short lessonTypeId;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<LessonAttachment> attachments = new ArrayList<>();
}