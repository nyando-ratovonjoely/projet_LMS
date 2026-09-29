package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.training.TrainingRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.AttachmentRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.CompetencyRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.LessonRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.ModuleRequest;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingCompetency;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.TrainingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TrainingService {

    private final TrainingRepository trainingRepository;
    private final ReferenceDataService referenceDataService;
    private final AuditService auditService;

    // Création d'une formation complète (au statut DRAFT), avec historique
    @Transactional
    public Long create(TrainingRequest request) {
        // 1. Règle métier
        checkCompetencies(request.competencies());

        // 2. Remplir la formation et toute sa structure
        Training training = new Training();
        training.setTrainingStatusId(referenceDataService.getId("trainingStatuses", "DRAFT"));
        copyFields(training, request);
        addModules(training, request.modules());

        // 3. Enregistrer (modules, leçons et pièces jointes suivent grâce à la cascade)
        Training saved = trainingRepository.save(training);

        // 4. Historique
        auditService.logCreate(AuditedEntity.TRAINING, saved.getId(), snapshot(saved));

        return saved.getId();
    }

    // ---------- REMPLISSAGE ----------

    // Informations générales, public cible et compétences
    private void copyFields(Training training, TrainingRequest request) {
        training.setTitle(request.title().trim());
        training.setDescription(request.description());
        training.setCategoryId(request.categoryId());
        training.setNumberOfDays(request.numberOfDays());
        training.setDeliveryModeId(request.deliveryModeId());
        training.setLevelId(request.levelId());
        training.setProviderTypeId(request.providerTypeId());
        training.setMaxParticipants(request.maxParticipants());
        training.setOutline(request.outline());
        training.setOutcomes(request.outcomes());

        training.getTargetRoleIds().clear();
        if (request.targetRoleIds() != null) {
            training.getTargetRoleIds().addAll(request.targetRoleIds());
        }

        training.getCompetencies().clear();
        if (request.competencies() != null) {
            for (CompetencyRequest c : request.competencies()) {
                training.getCompetencies().add(new TrainingCompetency(c.competencyId(), c.competencyLevelId()));
            }
        }
    }

    // Modules, dans l'ordre du formulaire (position 1, 2, 3…)
    private void addModules(Training training, List<ModuleRequest> modules) {
        if (modules == null) {
            return;
        }
        Short linkTypeId = referenceDataService.getId("attachmentTypes", "LINK");
        int position = 1;
        for (ModuleRequest m : modules) {
            TrainingModule module = new TrainingModule();
            module.setTraining(training);
            module.setTitle(m.title().trim());
            module.setPosition(position++);
            addLessons(module, m.lessons(), linkTypeId);
            training.getModules().add(module);
        }
    }

    // Leçons d'un module, dans l'ordre
    private void addLessons(TrainingModule module, List<LessonRequest> lessons, Short linkTypeId) {
        if (lessons == null) {
            return;
        }
        int position = 1;
        for (LessonRequest l : lessons) {
            Lesson lesson = new Lesson();
            lesson.setModule(module);
            lesson.setTitle(l.title().trim());
            lesson.setPosition(position++);
            lesson.setLessonTypeId(l.lessonTypeId());
            lesson.setDurationMinutes(l.durationMinutes());
            addAttachments(lesson, l.attachments(), linkTypeId);
            module.getLessons().add(lesson);
        }
    }

    // Pièces jointes d'une leçon, dans l'ordre
    private void addAttachments(Lesson lesson, List<AttachmentRequest> attachments, Short linkTypeId) {
        if (attachments == null) {
            return;
        }
        int position = 1;
        for (AttachmentRequest a : attachments) {
            // Règle : une pièce jointe de type lien doit avoir une adresse
            boolean isLink = a.attachmentTypeId().equals(linkTypeId);
            if (isLink && (a.externalLink() == null || a.externalLink().isBlank())) {
                throw new BusinessException("Le lien est obligatoire pour une pièce jointe de type lien");
            }

            LessonAttachment attachment = new LessonAttachment();
            attachment.setLesson(lesson);
            attachment.setAttachmentTypeId(a.attachmentTypeId());
            attachment.setName(a.name().trim());
            attachment.setFileExtension(a.fileExtension());
            attachment.setExternalLink(a.externalLink());
            attachment.setPosition(position++);
            lesson.getAttachments().add(attachment);
        }
    }

    // ---------- RÈGLE MÉTIER ----------

    // Une compétence ne peut être ajoutée qu'une seule fois
    private void checkCompetencies(List<CompetencyRequest> competencies) {
        if (competencies == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (CompetencyRequest c : competencies) {
            if (!seen.add(c.competencyId())) {
                throw new BusinessException("Une compétence ne peut être ajoutée qu'une seule fois");
            }
        }
    }

    // ---------- HISTORIQUE ----------

    // "Photo" de la formation pour l'historique
    private Map<String, String> snapshot(Training training) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("title", training.getTitle());
        values.put("description", training.getDescription());
        values.put("categoryId", AuditService.str(training.getCategoryId()));
        values.put("numberOfDays", AuditService.str(training.getNumberOfDays()));
        values.put("deliveryModeId", AuditService.str(training.getDeliveryModeId()));
        values.put("levelId", AuditService.str(training.getLevelId()));
        values.put("providerTypeId", AuditService.str(training.getProviderTypeId()));
        values.put("maxParticipants", AuditService.str(training.getMaxParticipants()));
        values.put("outline", training.getOutline());
        values.put("outcomes", training.getOutcomes());
        values.put("statusId", AuditService.str(training.getTrainingStatusId()));

        // Public cible, ex : "1,4,7" (trié pour pouvoir comparer)
        List<String> roleIds = new ArrayList<>();
        for (Short roleId : training.getTargetRoleIds()) {
            roleIds.add(roleId.toString());
        }
        Collections.sort(roleIds);
        values.put("targetRoleIds", String.join(",", roleIds));

        // Compétences, ex : "1:2,3:1" (compétence:niveau)
        List<String> competencies = new ArrayList<>();
        for (TrainingCompetency c : training.getCompetencies()) {
            competencies.add(c.getCompetencyId() + ":" + c.getCompetencyLevelId());
        }
        Collections.sort(competencies);
        values.put("competencies", String.join(",", competencies));

        // Structure : nombre de modules et de leçons
        int lessonCount = 0;
        for (TrainingModule module : training.getModules()) {
            lessonCount += module.getLessons().size();
        }
        values.put("moduleCount", String.valueOf(training.getModules().size()));
        values.put("lessonCount", String.valueOf(lessonCount));

        return values;
    }
}