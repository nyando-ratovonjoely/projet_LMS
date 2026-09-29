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
import com.spoonconsulting.lms.repository.ReferenceDataViewRepository;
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
    private final ReferenceDataViewRepository referenceDataViewRepository;
    private final AuditService auditService;

    // Création d'une formation complète (au statut DRAFT), avec historique
    @Transactional
    public Long create(TrainingRequest request) {
        // 1. Règles métier
        checkCompetencies(request.competencies());
        checkAttachments(request.modules());

        // 2. Remplir la formation
        Training training = new Training();
        training.setTrainingStatusId(referenceId("trainingStatuses", "DRAFT"));
        copyFields(training, request);
        addModules(training, request.modules());

        // 3. Enregistrer (modules, leçons et pièces jointes sont enregistrés avec, grâce à la cascade)
        Training saved = trainingRepository.save(training);

        // 4. Historique
        auditService.logCreate(AuditedEntity.TRAINING, saved.getId(), snapshot(saved));

        return saved.getId();
    }

    // ---------- REMPLISSAGE ----------

    // Recopie les informations générales, le public cible et les compétences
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

    // Crée les modules, leur leçons et leurs pièces jointes, avec leur position (1, 2, 3…)
    private void addModules(Training training, List<ModuleRequest> modules) {
        if (modules == null) {
            return;
        }
        int modulePosition = 1;
        for (ModuleRequest moduleRequest : modules) {
            TrainingModule module = new TrainingModule();
            module.setTraining(training);
            module.setTitle(moduleRequest.title().trim());
            module.setPosition(modulePosition++);

            if (moduleRequest.lessons() != null) {
                int lessonPosition = 1;
                for (LessonRequest lessonRequest : moduleRequest.lessons()) {
                    Lesson lesson = new Lesson();
                    lesson.setModule(module);
                    lesson.setTitle(lessonRequest.title().trim());
                    lesson.setPosition(lessonPosition++);
                    lesson.setLessonTypeId(lessonRequest.lessonTypeId());
                    lesson.setDurationMinutes(lessonRequest.durationMinutes());

                    if (lessonRequest.attachments() != null) {
                        int attachmentPosition = 1;
                        for (AttachmentRequest a : lessonRequest.attachments()) {
                            LessonAttachment attachment = new LessonAttachment();
                            attachment.setLesson(lesson);
                            attachment.setAttachmentTypeId(a.attachmentTypeId());
                            attachment.setName(a.name().trim());
                            attachment.setFileExtension(a.fileExtension());
                            attachment.setExternalLink(a.externalLink());
                            attachment.setPosition(attachmentPosition++);
                            lesson.getAttachments().add(attachment);
                        }
                    }
                    module.getLessons().add(lesson);
                }
            }
            training.getModules().add(module);
        }
    }

    // ---------- RÈGLES MÉTIER ----------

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

    // Une pièce jointe de type lien doit avoir une adresse
    private void checkAttachments(List<ModuleRequest> modules) {
        if (modules == null) {
            return;
        }
        Short linkTypeId = referenceId("attachmentTypes", "LINK");
        for (ModuleRequest m : modules) {
            if (m.lessons() == null) continue;
            for (LessonRequest l : m.lessons()) {
                if (l.attachments() == null) continue;
                for (AttachmentRequest a : l.attachments()) {
                    boolean isLink = a.attachmentTypeId().equals(linkTypeId);
                    if (isLink && (a.externalLink() == null || a.externalLink().isBlank())) {
                        throw new BusinessException("Le lien est obligatoire pour une pièce jointe de type lien");
                    }
                }
            }
        }
    }

    // ---------- UTILITAIRES ----------

    // Id d'une valeur de référence à partir de son code (ex : DRAFT), jamais écrit en dur
    private Short referenceId(String refType, String code) {
        return referenceDataViewRepository.findByRefTypeAndCode(refType, code)
                .orElseThrow(() -> new IllegalStateException("Référence manquante : " + refType + " " + code))
                .getRefId();
    }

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