package com.spoonconsulting.lms.dto.training;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.List;

// Données envoyées par le formulaire de formation (toute la structure en une fois)
public record TrainingRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title: 200 characters maximum")
        String title,

        String description,

        @NotNull(message = "Category is required")
        Short categoryId,

        @NotNull(message = "Number of days is required")
        @DecimalMin(value = "0.1", message = "Number of days must be greater than 0")
        @Digits(integer = 3, fraction = 1, message = "Number of days: 1 decimal maximum (e.g. 0.5)")
        BigDecimal numberOfDays,

        @NotNull(message = "Delivery mode is required")
        Short deliveryModeId,

        @NotNull(message = "Level is required")
        Short levelId,

        @NotNull(message = "Provider is required")
        Short providerTypeId,

        @Min(value = 1, message = "Number of seats must be at least 1")
        Integer maxParticipants,

        @Size(max = 131072, message = "Outline: text is too long")
        String outline,

        @Size(max = 255, message = "Outcomes: 255 characters maximum")
        String outcomes,

        List<Short> targetRoleIds,

        @Valid
        List<CompetencyRequest> competencies,

        @Valid
        List<ModuleRequest> modules
) {

    // Une compétence + son niveau
    public record CompetencyRequest(
            @NotNull(message = "Choose a competency")
            Long competencyId,

            @NotNull(message = "Choose the competency level")
            Short competencyLevelId
    ) {
    }

    // Un module et ses leçons
    public record ModuleRequest(
            @NotBlank(message = "Module title is required")
            @Size(max = 200, message = "Module title: 200 characters maximum")
            String title,

            @Valid
            List<LessonRequest> lessons
    ) {
    }

    // Une leçon et ses pièces jointes
    public record LessonRequest(
            @NotBlank(message = "Lesson title is required")
            @Size(max = 200, message = "Lesson title: 200 characters maximum")
            String title,

            @NotNull(message = "Lesson type is required")
            Short lessonTypeId,

            @NotNull(message = "Lesson duration is required")
            @Min(value = 1, message = "Duration must be at least 1 minute")
            Integer durationMinutes,

            @Valid
            List<AttachmentRequest> attachments
    ) {
    }

    // Une pièce jointe : fichier (nom + extension) ou lien
    public record AttachmentRequest(
            @NotNull(message = "Attachment type is required")
            Short attachmentTypeId,

            @NotBlank(message = "Attachment name is required")
            @Size(max = 255, message = "Attachment name: 255 characters maximum")
            String name,

            @Size(max = 10, message = "Extension: 10 characters maximum")
            String fileExtension,

            @Size(max = 500, message = "Link: 500 characters maximum")
            String externalLink,

                // Adresse du PDF importé (renvoyée par POST /api/files), ex : /files/3f2a....pdf
            @Pattern(regexp = "^/files/[0-9a-f\\-]{36}\\.pdf$", message = "Invalid PDF file")
            String fileUrl
    ) {
    }
}