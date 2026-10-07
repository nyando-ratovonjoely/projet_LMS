package com.spoonconsulting.lms.dto.training;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

// Données envoyées par le formulaire de formation (toute la structure en une fois)
public record TrainingRequest(

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 200, message = "Titre : 200 caractères maximum")
        String title,

        String description,

        @NotNull(message = "La catégorie est obligatoire")
        Short categoryId,

        @NotNull(message = "Le nombre de jours est obligatoire")
        @DecimalMin(value = "0.1", message = "Le nombre de jours doit être supérieur à 0")
        @Digits(integer = 3, fraction = 1, message = "Nombre de jours : 1 décimale maximum (ex : 0.5)")
        BigDecimal numberOfDays,

        @NotNull(message = "Le mode est obligatoire")
        Short deliveryModeId,

        @NotNull(message = "Le niveau est obligatoire")
        Short levelId,

        @NotNull(message = "Le fournisseur est obligatoire")
        Short providerTypeId,

        @Min(value = 1, message = "Le nombre de places doit être d'au moins 1")
        Integer maxParticipants,

        @Size(max = 131072, message = "Outline : texte trop long")
        String outline,

        @Size(max = 255, message = "Outcomes : 255 caractères maximum")
        String outcomes,

        List<Short> targetRoleIds,

        @Valid
        List<CompetencyRequest> competencies,

        @Valid
        List<ModuleRequest> modules
) {

    // Une compétence + son niveau
    public record CompetencyRequest(
            @NotNull(message = "Choisissez une compétence")
            Long competencyId,

            @NotNull(message = "Choisissez le niveau de la compétence")
            Short competencyLevelId
    ) {
    }

    // Un module et ses leçons
    public record ModuleRequest(
            @NotBlank(message = "Le titre du module est obligatoire")
            @Size(max = 200, message = "Titre du module : 200 caractères maximum")
            String title,

            @Valid
            List<LessonRequest> lessons
    ) {
    }

    // Une leçon et ses pièces jointes
    public record LessonRequest(
            @NotBlank(message = "Le titre de la leçon est obligatoire")
            @Size(max = 200, message = "Titre de la leçon : 200 caractères maximum")
            String title,

            @NotNull(message = "Le type de leçon est obligatoire")
            Short lessonTypeId,

            @NotNull(message = "La durée de la leçon est obligatoire")
            @Min(value = 1, message = "La durée doit être d'au moins 1 minute")
            Integer durationMinutes,

            @Valid
            List<AttachmentRequest> attachments
    ) {
    }

    // Une pièce jointe : fichier (nom + extension) ou lien
    public record AttachmentRequest(
            @NotNull(message = "Le type de pièce jointe est obligatoire")
            Short attachmentTypeId,

            @NotBlank(message = "Le nom de la pièce jointe est obligatoire")
            @Size(max = 255, message = "Nom de la pièce jointe : 255 caractères maximum")
            String name,

            @Size(max = 10, message = "Extension : 10 caractères maximum")
            String fileExtension,

            @Size(max = 500, message = "Lien : 500 caractères maximum")
            String externalLink
    ) {
    }
}