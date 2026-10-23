package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.training.TrainingDetailDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;
import com.spoonconsulting.lms.dto.training.TrainingRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.AttachmentRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.CompetencyRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.LessonRequest;
import com.spoonconsulting.lms.dto.training.TrainingRequest.ModuleRequest;
import com.spoonconsulting.lms.entity.LearningPath;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingCompetency;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompetencyRepository;
import com.spoonconsulting.lms.repository.LearningPathRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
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
    private final TrainingListViewRepository trainingListViewRepository;
    private final TrainerRepository trainerRepository;
    private final StatusHistoryService statusHistoryService;
    private final CompetencyRepository competencyRepository;
    private final SessionListViewRepository sessionListViewRepository;
    private final LearningPathRepository learningPathRepository;

    // Création d'une formation complète (au statut DRAFT), avec historique
    @Transactional
    public Long create(TrainingRequest request) {
        // 1. Règles métier
        checkReferences(request);
        checkCompetencies(request.competencies());

        // 2. Remplir la formation et toute sa structure
        Training training = new Training();
        copyFields(training, request);
        addModules(training, request.modules());

        // 3. Enregistrer (modules, leçons et pièces jointes suivent grâce à la cascade)
        Training saved = trainingRepository.save(training);

        // Statut de départ : DRAFT (première ligne de l'historique des statuts)
        statusHistoryService.changeTrainingStatus(saved.getId(), "DRAFT");

        // 4. Historique
        auditService.logCreate(AuditedEntity.TRAINING, saved.getId(), snapshot(saved));

        return saved.getId();
    }

    // ---------- DÉTAIL ET MODIFICATION ----------

    // Détail complet d'une formation (erreur 404 si elle n'existe pas)
    @Transactional(readOnly = true)
    public TrainingDetailDto getById(Long id) {
        return TrainingDetailDto.from(findTraining(id), statusHistoryService.getTrainingStatusId(id));
    }

    // Modification d'une formation existante (même id, même date de création), avec historique
    @Transactional
    public void update(Long id, TrainingRequest request) {
        // 1. Trouver la formation + règle métier
        Training training = findTraining(id);

        // Statut avant la modification (pour la règle ARCHIVED → DRAFT)
        String statusBefore = statusHistoryService.getTrainingStatusCode(id);

        checkReferences(request);
        checkCompetencies(request.competencies());

        // Règle : une formation publiée doit garder au moins une leçon (même règle que publish)
        if (statusBefore.equals("PUBLISHED") && countRequestLessons(request.modules()) == 0) {
            throw new BusinessException("A published training must keep at least one lesson");
        }

        // 2. Photo avant
        Map<String, String> before = snapshot(training);

        // 3. Informations générales, public cible, compétences
        copyFields(training, request);

        // 4. Structure : on supprime l'ancienne (exécuté tout de suite avec flush),
        //    puis on recrée celle du formulaire
        training.getModules().clear();
        trainingRepository.flush();
        addModules(training, request.modules());
        trainingRepository.save(training);

        // 5. Photo après + historique (seulement ce qui a changé)
        auditService.logUpdate(AuditedEntity.TRAINING, training.getId(), before, snapshot(training));

        // Règle : une formation archivée qui est modifiée repasse en brouillon
        if (statusBefore.equals("ARCHIVED")) {
            statusHistoryService.changeTrainingStatus(id, "DRAFT");
        }
    }

    // ---------- CATALOGUE ----------

    // Liste de toutes les formations (via la vue v_training_list)
    @Transactional(readOnly = true)
    public List<TrainingListDto> getAll() {
        List<TrainingListDto> result = new ArrayList<>();
        for (TrainingListView view : trainingListViewRepository.findAllByOrderByUpdatedAtDesc()) {
            result.add(TrainingListDto.from(view));
        }
        return result;
    }

    // ---------- PUBLICATION ----------

    // Publie une formation (DRAFT → PUBLISHED) ou la republie (ARCHIVED → PUBLISHED)
    @Transactional
    public void publish(Long id) {
        Training training = findTraining(id);

        // Règle 1 : elle ne doit pas être déjà publiée
        if (statusHistoryService.getTrainingStatusCode(id).equals("PUBLISHED")) {
            throw new BusinessException("This training is already published");
        }

        // Règle 2 : une formation sans leçon ne peut pas être publiée
        if (countLessons(training) == 0) {
            throw new BusinessException("Cannot publish a training without any lesson");
        }

        statusHistoryService.changeTrainingStatus(id, "PUBLISHED");
    }

    // Archive une formation (retrait du catalogue), à tout moment ; elle pourra être republiée
    @Transactional
    public void archive(Long id) {
        findTraining(id);   // erreur 404 si elle n'existe pas

        // Règle : elle ne doit pas être déjà archivée
        if (statusHistoryService.getTrainingStatusCode(id).equals("ARCHIVED")) {
            throw new BusinessException("This training is already archived");
        }

        checkNoActiveSessions(id);
        checkNotInPublishedLearningPath(id);

        statusHistoryService.changeTrainingStatus(id, "ARCHIVED");
    }

    // ---------- DUPLICATION ----------

    // Copie complète d'une formation, au statut DRAFT, avec historique
    @Transactional
    public Long duplicate(Long id) {
        Training source = findTraining(id);

        Training copy = new Training();
        copy.setTitle(copyTitle(source.getTitle()));
        copy.setDescription(source.getDescription());
        copy.setCategoryId(source.getCategoryId());
        copy.setNumberOfDays(source.getNumberOfDays());
        copy.setDeliveryModeId(source.getDeliveryModeId());
        copy.setLevelId(source.getLevelId());
        copy.setProviderTypeId(source.getProviderTypeId());
        copy.setMaxParticipants(source.getMaxParticipants());
        copy.setOutline(source.getOutline());
        copy.setOutcomes(source.getOutcomes());

        copy.getTargetRoleIds().addAll(source.getTargetRoleIds());
        for (TrainingCompetency c : source.getCompetencies()) {
            copy.getCompetencies().add(new TrainingCompetency(c.getCompetencyId(), c.getCompetencyLevelId()));
        }
        for (TrainingModule module : source.getModules()) {
            copy.getModules().add(copyModule(module, copy));
        }

        Training saved = trainingRepository.save(copy);

        // La copie commence toujours en DRAFT
        statusHistoryService.changeTrainingStatus(saved.getId(), "DRAFT");

        auditService.logCreate(AuditedEntity.TRAINING, saved.getId(), snapshot(saved));
        return saved.getId();
    }

    // ---------- FORMATEURS AFFECTÉS ----------

    // Affecte un formateur à une formation publiée, avec historique
    @Transactional
    public void assignTrainer(Long id, Long trainerId) {
        Training training = findTraining(id);

        // Règle 1 : seulement sur une formation publiée
        if (!statusHistoryService.getTrainingStatusCode(id).equals("PUBLISHED")) {
            throw new BusinessException("Trainers can only be assigned to a published training");
        }

        // Règle 2 : le formateur doit exister et être actif
        Trainer trainer = trainerRepository.findById(trainerId)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer", trainerId));
        if (!statusHistoryService.isTrainerActive(trainerId)) {
            throw new BusinessException("This trainer is inactive and cannot be assigned");
        }

        // Règle 3 : pas deux fois le même formateur
        if (training.getTrainerIds().contains(trainerId)) {
            throw new BusinessException("This trainer is already assigned to this training");
        }

        Map<String, String> before = snapshot(training);
        training.getTrainerIds().add(trainerId);
        trainingRepository.save(training);
        auditService.logUpdate(AuditedEntity.TRAINING, training.getId(), before, snapshot(training));
    }

    // Retire un formateur d'une formation, avec historique
    @Transactional
    public void unassignTrainer(Long id, Long trainerId) {
        Training training = findTraining(id);

        if (!training.getTrainerIds().contains(trainerId)) {
            throw new BusinessException("This trainer is not assigned to this training");
        }

        Map<String, String> before = snapshot(training);
        training.getTrainerIds().remove(trainerId);
        trainingRepository.save(training);
        auditService.logUpdate(AuditedEntity.TRAINING, training.getId(), before, snapshot(training));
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
                throw new BusinessException("A link is required for a link attachment");
            }

            LessonAttachment attachment = new LessonAttachment();
            attachment.setLesson(lesson);
            attachment.setAttachmentTypeId(a.attachmentTypeId());
            attachment.setName(a.name().trim());
            attachment.setFileExtension(a.fileExtension());
            attachment.setExternalLink(a.externalLink());
            attachment.setFileUrl(a.fileUrl());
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
                throw new BusinessException("A competency can be added only once");
            }
        }
    }

    // Règle : pas d'archivage tant que la formation a des sessions planifiées ou en cours
    private void checkNoActiveSessions(Long trainingId) {
        if (sessionListViewRepository.existsByTrainingIdAndStatusCodeIn(
                trainingId, List.of("PLANNED", "IN_PROGRESS"))) {
            throw new BusinessException("This training has planned or in-progress sessions: "
                    + "cancel them before archiving it");
        }
    }

    // Règle : pas d'archivage tant que la formation fait partie d'un parcours publié
    private void checkNotInPublishedLearningPath(Long trainingId) {
        for (LearningPath path : learningPathRepository.findDistinctBySectionsTrainingsTrainingId(trainingId)) {
            if (statusHistoryService.getLearningPathStatusCode(path.getId()).equals("PUBLISHED")) {
                throw new BusinessException("This training is part of the published learning path \""
                        + path.getName() + "\": archive the learning path first");
            }
        }
    }

    // Règle : chaque id de référence du formulaire doit exister (erreur 400 au lieu de 500)
    private void checkReferences(TrainingRequest request) {
        referenceDataService.checkExists("trainingCategories", request.categoryId(), "category");
        referenceDataService.checkExists("deliveryModes", request.deliveryModeId(), "delivery mode");
        referenceDataService.checkExists("trainingLevels", request.levelId(), "level");
        referenceDataService.checkExists("trainerTypes", request.providerTypeId(), "provider type");

        if (request.targetRoleIds() != null) {
            for (Short roleId : request.targetRoleIds()) {
                referenceDataService.checkExists("targetRoles", roleId, "target role");
            }
        }

        if (request.competencies() != null) {
            for (CompetencyRequest c : request.competencies()) {
                if (!competencyRepository.existsById(c.competencyId())) {
                    throw new BusinessException("Invalid competency (id " + c.competencyId() + ")");
                }
                referenceDataService.checkExists("competencyLevels", c.competencyLevelId(), "competency level");
            }
        }

        checkStructureReferences(request.modules());
    }

    // Même règle pour la structure : types de leçon et types de pièce jointe
    private void checkStructureReferences(List<ModuleRequest> modules) {
        if (modules == null) {
            return;
        }
        for (ModuleRequest m : modules) {
            if (m.lessons() == null) {
                continue;
            }
            for (LessonRequest l : m.lessons()) {
                referenceDataService.checkExists("lessonTypes", l.lessonTypeId(), "lesson type");
                if (l.attachments() == null) {
                    continue;
                }
                for (AttachmentRequest a : l.attachments()) {
                    referenceDataService.checkExists("attachmentTypes", a.attachmentTypeId(), "attachment type");
                }
            }
        }
    }

    // ---------- UTILITAIRES ----------

    // Trouve une formation ou lance une erreur 404
    private Training findTraining(Long id) {
        return trainingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Training", id));
    }

    // Nombre total de leçons d'une formation
    private int countLessons(Training training) {
        int count = 0;
        for (TrainingModule module : training.getModules()) {
            count += module.getLessons().size();
        }
        return count;
    }

    // Nombre total de leçons envoyées par le formulaire
    private int countRequestLessons(List<ModuleRequest> modules) {
        int count = 0;
        if (modules == null) {
            return count;
        }
        for (ModuleRequest module : modules) {
            if (module.lessons() != null) {
                count += module.lessons().size();
            }
        }
        return count;
    }

    // Titre de la copie : "Titre (Copy)", sans dépasser 200 caractères
    private String copyTitle(String title) {
        String result = title + " (Copy)";
        return result.length() > 200 ? result.substring(0, 200) : result;
    }

    // Copie d'un module, avec ses leçons
    private TrainingModule copyModule(TrainingModule source, Training training) {
        TrainingModule module = new TrainingModule();
        module.setTraining(training);
        module.setTitle(source.getTitle());
        module.setPosition(source.getPosition());
        for (Lesson lesson : source.getLessons()) {
            module.getLessons().add(copyLesson(lesson, module));
        }
        return module;
    }

    // Copie d'une leçon, avec ses pièces jointes
    private Lesson copyLesson(Lesson source, TrainingModule module) {
        Lesson lesson = new Lesson();
        lesson.setModule(module);
        lesson.setTitle(source.getTitle());
        lesson.setPosition(source.getPosition());
        lesson.setLessonTypeId(source.getLessonTypeId());
        lesson.setDurationMinutes(source.getDurationMinutes());
        for (LessonAttachment attachment : source.getAttachments()) {
            lesson.getAttachments().add(copyAttachment(attachment, lesson));
        }
        return lesson;
    }

    // Copie d'une pièce jointe
    private LessonAttachment copyAttachment(LessonAttachment source, Lesson lesson) {
        LessonAttachment attachment = new LessonAttachment();
        attachment.setLesson(lesson);
        attachment.setAttachmentTypeId(source.getAttachmentTypeId());
        attachment.setName(source.getName());
        attachment.setFileUrl(source.getFileUrl());
        attachment.setFileExtension(source.getFileExtension());
        attachment.setExternalLink(source.getExternalLink());
        attachment.setPosition(source.getPosition());
        return attachment;
    }

    // Structure en texte pour l'historique, ex :
    // "Introduction (Overview [THEORY, 30min, Intro.pptx]) | Advanced (Case study [CASE_STUDY, 60min])"
    private String structureText(Training training) {
        List<String> modules = new ArrayList<>();
        for (TrainingModule module : training.getModules()) {
            List<String> lessons = new ArrayList<>();
            for (Lesson lesson : module.getLessons()) {
                // Pièces jointes : nom du fichier ou adresse du lien
                List<String> attachments = new ArrayList<>();
                for (LessonAttachment attachment : lesson.getAttachments()) {
                    attachments.add(attachment.getName());
                }

                String details = referenceDataService.getCode("lessonTypes", lesson.getLessonTypeId())
                        + ", " + lesson.getDurationMinutes() + "min";
                if (!attachments.isEmpty()) {
                    details += ", " + String.join(" + ", attachments);
                }
                lessons.add(lesson.getTitle() + " [" + details + "]");
            }
            modules.add(module.getTitle() + " (" + String.join(", ", lessons) + ")");
        }
        return String.join(" | ", modules);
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

        // Formateurs affectés, ex : "2,5" (trié pour pouvoir comparer)
        List<String> trainerIds = new ArrayList<>();
        for (Long trainerId : training.getTrainerIds()) {
            trainerIds.add(trainerId.toString());
        }
        Collections.sort(trainerIds);
        values.put("trainerIds", String.join(",", trainerIds));

        // Structure : nombre de modules et de leçons
        values.put("moduleCount", String.valueOf(training.getModules().size()));
        values.put("lessonCount", String.valueOf(countLessons(training)));
        values.put("structure", structureText(training));

        return values;
    }
}