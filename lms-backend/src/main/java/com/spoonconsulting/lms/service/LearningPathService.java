package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.learningpath.LearningPathDetailDto;
import com.spoonconsulting.lms.dto.learningpath.LearningPathListDto;
import com.spoonconsulting.lms.dto.learningpath.LearningPathRequest;
import com.spoonconsulting.lms.dto.learningpath.LearningPathRequest.SectionRequest;
import com.spoonconsulting.lms.entity.LearningPath;
import com.spoonconsulting.lms.entity.LearningPathSection;
import com.spoonconsulting.lms.entity.LearningPathSectionTraining;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.LearningPathListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.LearningPathListViewRepository;
import com.spoonconsulting.lms.repository.LearningPathRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LearningPathService {

    private final LearningPathRepository learningPathRepository;
    private final LearningPathListViewRepository learningPathListViewRepository;
    private final TrainingRepository trainingRepository;
    private final StatusHistoryService statusHistoryService;
    private final AuditService auditService;

    // ---------- LECTURE ----------

    // Liste de tous les parcours (via la vue v_learning_path_list)
    @Transactional(readOnly = true)
    public List<LearningPathListDto> getAll() {
        List<LearningPathListDto> result = new ArrayList<>();
        for (LearningPathListView view : learningPathListViewRepository.findAllByOrderByUpdatedAtDesc()) {
            result.add(LearningPathListDto.from(view));
        }
        return result;
    }

    // Détail d'un parcours (erreur 404 s'il n'existe pas)
    @Transactional(readOnly = true)
    public LearningPathDetailDto getById(Long id) {
        LearningPath path = findLearningPath(id);
        return LearningPathDetailDto.from(path, statusHistoryService.getLearningPathStatusId(id));
    }

    // ---------- CRÉATION ----------

    // Création d'un parcours complet (au statut DRAFT), avec historique
    @Transactional
    public Long create(LearningPathRequest request) {
        // 1. Règles métier sur les formations
        checkTrainings(request.sections());

        // 2. Remplir le parcours et ses sections
        LearningPath path = new LearningPath();
        path.setName(request.name().trim());
        path.setDescription(request.description());
        addSections(path, request.sections());

        // 3. Enregistrer (les sections et leurs formations suivent grâce à la cascade)
        LearningPath saved = learningPathRepository.save(path);

        // 4. Statut de départ : DRAFT
        statusHistoryService.changeLearningPathStatus(saved.getId(), "DRAFT");

        // 5. Historique du contenu
        auditService.logCreate(AuditedEntity.LEARNING_PATH, saved.getId(), snapshot(saved));

        return saved.getId();
    }

        // ---------- MODIFICATION ----------

    // Modification d'un parcours (même id, même date de création), avec historique
    @Transactional
    public void update(Long id, LearningPathRequest request) {
        // 1. Trouver le parcours + son statut avant la modification
        LearningPath path = findLearningPath(id);
        String statusBefore = statusHistoryService.getLearningPathStatusCode(id);

        // 2. Mêmes règles qu'à la création
        checkTrainings(request.sections());

        // 3. Photo avant
        Map<String, String> before = snapshot(path);

        // 4. Informations + structure remplacée (anciennes sections supprimées tout de suite avec flush)
        path.setName(request.name().trim());
        path.setDescription(request.description());
        path.getSections().clear();
        learningPathRepository.flush();
        addSections(path, request.sections());
        learningPathRepository.save(path);

        // 5. Photo après + historique du contenu
        auditService.logUpdate(AuditedEntity.LEARNING_PATH, id, before, snapshot(path));

        // 6. Règle : un parcours archivé qui est modifié repasse en brouillon
        if (statusBefore.equals("ARCHIVED")) {
            statusHistoryService.changeLearningPathStatus(id, "DRAFT");
        }
    }
    
    // ---------- STATUTS ----------

    // Publie (DRAFT → PUBLISHED) ou republie (ARCHIVED → PUBLISHED) un parcours
    @Transactional
    public void publish(Long id) {
        LearningPath path = findLearningPath(id);

        // Règle 1 : il ne doit pas être déjà publié
        if (statusHistoryService.getLearningPathStatusCode(id).equals("PUBLISHED")) {
            throw new BusinessException("This learning path is already published");
        }

        // Règle 2 : toutes ses formations doivent encore être publiées
        for (LearningPathSection section : path.getSections()) {
            for (LearningPathSectionTraining item : section.getTrainings()) {
                if (!statusHistoryService.getTrainingStatusCode(item.getTrainingId()).equals("PUBLISHED")) {
                    throw new BusinessException("Cannot publish: the training \""
                            + trainingTitle(item.getTrainingId()) + "\" is no longer published");
                }
            }
        }

        statusHistoryService.changeLearningPathStatus(id, "PUBLISHED");
    }

    // Archive un parcours (retrait), à tout moment ; il pourra être republié
    @Transactional
    public void archive(Long id) {
        findLearningPath(id);   // erreur 404 s'il n'existe pas

        // Règle : il ne doit pas être déjà archivé
        if (statusHistoryService.getLearningPathStatusCode(id).equals("ARCHIVED")) {
            throw new BusinessException("This learning path is already archived");
        }

        statusHistoryService.changeLearningPathStatus(id, "ARCHIVED");
    }

    // ---------- RÈGLES MÉTIER ----------

    // Chaque formation : une seule fois dans le parcours, elle doit exister et être publiée
    private void checkTrainings(List<SectionRequest> sections) {
        Set<Long> seen = new HashSet<>();
        for (SectionRequest section : sections) {
            for (Long trainingId : section.trainingIds()) {
                // Règle : une seule fois dans tout le parcours
                if (!seen.add(trainingId)) {
                    throw new BusinessException("A training can appear only once in the learning path");
                }

                // Règle : la formation doit exister
                Training training = trainingRepository.findById(trainingId)
                        .orElseThrow(() -> new BusinessException("The training " + trainingId + " does not exist"));

                // Règle : la formation doit être publiée
                if (!statusHistoryService.getTrainingStatusCode(trainingId).equals("PUBLISHED")) {
                    throw new BusinessException("The training \"" + training.getTitle() + "\" is not published");
                }
            }
        }
    }

    // ---------- REMPLISSAGE ----------

    // Sections dans l'ordre du formulaire, et formations dans l'ordre de chaque section
    private void addSections(LearningPath path, List<SectionRequest> sections) {
        int sectionPosition = 1;
        for (SectionRequest s : sections) {
            LearningPathSection section = new LearningPathSection();
            section.setLearningPath(path);
            section.setTitle(s.title().trim());
            section.setPosition(sectionPosition++);

            int trainingPosition = 1;
            for (Long trainingId : s.trainingIds()) {
                section.getTrainings().add(new LearningPathSectionTraining(trainingId, trainingPosition++));
            }
            path.getSections().add(section);
        }
    }

    // ---------- HISTORIQUE ----------

    // "Photo" du parcours pour l'historique du contenu
    private Map<String, String> snapshot(LearningPath path) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("name", path.getName());
        values.put("description", path.getDescription());
        values.put("structure", structureText(path));
        return values;
    }

    // Structure en texte, ex : "Fondamentaux (Salesforce Basics, Data Model) | Approfondissement (Apex)"
    private String structureText(LearningPath path) {
        List<String> sections = new ArrayList<>();
        for (LearningPathSection section : path.getSections()) {
            List<String> titles = new ArrayList<>();
            for (LearningPathSectionTraining item : section.getTrainings()) {
                titles.add(trainingTitle(item.getTrainingId()));
            }
            sections.add(section.getTitle() + " (" + String.join(", ", titles) + ")");
        }
        return String.join(" | ", sections);
    }

    // ---------- UTILITAIRES ----------

    // Trouve un parcours ou lance une erreur 404
    private LearningPath findLearningPath(Long id) {
        return learningPathRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learning path", id));
    }

    // Titre d'une formation (ou "#id" si elle n'existe plus)
    private String trainingTitle(Long trainingId) {
        return trainingRepository.findById(trainingId)
                .map(training -> training.getTitle())
                .orElse("#" + trainingId);
    }
}