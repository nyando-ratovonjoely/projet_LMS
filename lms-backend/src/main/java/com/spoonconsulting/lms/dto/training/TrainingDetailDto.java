package com.spoonconsulting.lms.dto.training;

import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingCompetency;
import com.spoonconsulting.lms.entity.TrainingModule;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Toute la formation (avec sa structure), pour le formulaire de modification
public record TrainingDetailDto(
        Long id,
        String title,
        String description,
        Short categoryId,
        BigDecimal numberOfDays,
        Short deliveryModeId,
        Short levelId,
        Short providerTypeId,
        Integer maxParticipants,
        String outline,
        String outcomes,
        Short statusId,
        List<Short> targetRoleIds,
        List<CompetencyDto> competencies,
        List<ModuleDto> modules,
        Instant createdAt,
        Instant updatedAt,
        List<Long> trainerIds
) {

    public record CompetencyDto(Long competencyId, Short competencyLevelId) {
    }

    public record ModuleDto(Long id, String title, List<LessonDto> lessons) {
    }

    public record LessonDto(Long id, String title, Short lessonTypeId, Integer durationMinutes,
                            List<AttachmentDto> attachments) {
    }

    // fileUrl : adresse du PDF importé (vide pour un lien ou un ancien fichier sans import)
    public record AttachmentDto(Long id, Short attachmentTypeId, String name,
                                String fileExtension, String externalLink, String fileUrl) {
    }

    // Convertit la formation (et toute sa structure) en DTO
    public static TrainingDetailDto from(Training training, Short statusId) {
        List<CompetencyDto> competencies = new ArrayList<>();
        for (TrainingCompetency c : training.getCompetencies()) {
            competencies.add(new CompetencyDto(c.getCompetencyId(), c.getCompetencyLevelId()));
        }

        List<ModuleDto> modules = new ArrayList<>();
        for (TrainingModule module : training.getModules()) {
            List<LessonDto> lessons = new ArrayList<>();
            for (Lesson lesson : module.getLessons()) {
                List<AttachmentDto> attachments = new ArrayList<>();
                for (LessonAttachment a : lesson.getAttachments()) {
                    attachments.add(new AttachmentDto(a.getId(), a.getAttachmentTypeId(), a.getName(),
                            a.getFileExtension(), a.getExternalLink(), a.getFileUrl()));
                }
                lessons.add(new LessonDto(lesson.getId(), lesson.getTitle(), lesson.getLessonTypeId(),
                        lesson.getDurationMinutes(), attachments));
            }
            modules.add(new ModuleDto(module.getId(), module.getTitle(), lessons));
        }

        return new TrainingDetailDto(training.getId(), training.getTitle(), training.getDescription(),
                training.getCategoryId(), training.getNumberOfDays(), training.getDeliveryModeId(),
                training.getLevelId(), training.getProviderTypeId(), training.getMaxParticipants(),
                training.getOutline(), training.getOutcomes(), statusId,
                new ArrayList<>(training.getTargetRoleIds()), competencies, modules,
                training.getCreatedAt(), training.getUpdatedAt(),
                new ArrayList<>(training.getTrainerIds()));
    }
}