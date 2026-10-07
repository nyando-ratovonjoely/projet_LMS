package com.spoonconsulting.lms.dto.learningpath;

import com.spoonconsulting.lms.entity.LearningPath;
import com.spoonconsulting.lms.entity.LearningPathSection;
import com.spoonconsulting.lms.entity.LearningPathSectionTraining;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Tout le parcours avec ses sections, pour l'accordéon (et plus tard la modification)
public record LearningPathDetailDto(
        Long id,
        String name,
        String description,
        Short statusId,
        List<SectionDto> sections,
        Instant createdAt,
        Instant updatedAt
) {

    // Une section et ses formations, dans l'ordre
    public record SectionDto(Long id, String title, List<Long> trainingIds) {
    }

    // Le statut vient de l'historique des statuts (passé en paramètre)
    public static LearningPathDetailDto from(LearningPath path, Short statusId) {
        List<SectionDto> sections = new ArrayList<>();
        for (LearningPathSection section : path.getSections()) {
            List<Long> trainingIds = new ArrayList<>();
            for (LearningPathSectionTraining item : section.getTrainings()) {
                trainingIds.add(item.getTrainingId());
            }
            sections.add(new SectionDto(section.getId(), section.getTitle(), trainingIds));
        }
        return new LearningPathDetailDto(path.getId(), path.getName(), path.getDescription(),
                statusId, sections, path.getCreatedAt(), path.getUpdatedAt());
    }
}