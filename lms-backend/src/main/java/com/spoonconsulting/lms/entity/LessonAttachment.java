package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une pièce jointe d'une leçon : fichier ou lien (table lesson_attachment)
@Getter
@Setter
@Entity
@Table(name = "lesson_attachment")
public class LessonAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Column(name = "attachment_type_id", nullable = false)
    private Short attachmentTypeId;

    // Rempli plus tard, avec le vrai import des fichiers
    @Column(name = "file_url", length = 500)
    private String fileUrl;

    @Column(name = "file_extension", length = 10)
    private String fileExtension;

    @Column(name = "external_link", length = 500)
    private String externalLink;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false)
    private Integer position;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}