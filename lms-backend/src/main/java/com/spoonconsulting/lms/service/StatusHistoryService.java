package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.status.AdminStatusHistory;
import com.spoonconsulting.lms.entity.status.CompanyStatusHistory;
import com.spoonconsulting.lms.entity.status.LearningPathStatusHistory;
import com.spoonconsulting.lms.entity.status.QuizStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainerStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingSessionStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingStatusHistory;
import com.spoonconsulting.lms.repository.status.AdminStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.CompanyStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.LearningPathStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.QuizStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.TrainerStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.TrainingSessionStatusHistoryRepository;
import com.spoonconsulting.lms.repository.status.TrainingStatusHistoryRepository;
import com.spoonconsulting.lms.security.CurrentAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Lecture et changement des statuts (cycle de vie), à un seul endroit.
// Changer un statut = AJOUTER une ligne d'historique (on n'écrase jamais rien).
// Statut actuel = la DERNIÈRE ligne de l'historique.
@Service
@RequiredArgsConstructor
public class StatusHistoryService {

    private final CompanyStatusHistoryRepository companyStatusHistoryRepository;
    private final TrainerStatusHistoryRepository trainerStatusHistoryRepository;
    private final TrainingStatusHistoryRepository trainingStatusHistoryRepository;
    private final ReferenceDataService referenceDataService;
    private final LearningPathStatusHistoryRepository learningPathStatusHistoryRepository;
    private final TrainingSessionStatusHistoryRepository trainingSessionStatusHistoryRepository;
    private final QuizStatusHistoryRepository quizStatusHistoryRepository;
    private final AdminStatusHistoryRepository adminStatusHistoryRepository;
    private final CurrentAdminService currentAdminService;

    // ---------- ENTREPRISES (ACTIVE / INACTIVE) ----------

    @Transactional
    public void changeCompanyStatus(Long companyId, String statusCode) {
        Short statusId = referenceDataService.getId("activationStatuses", statusCode);
        companyStatusHistoryRepository.save(new CompanyStatusHistory(companyId, statusId, currentAdminId()));
    }

    @Transactional(readOnly = true)
    public boolean isCompanyActive(Long companyId) {
        CompanyStatusHistory last = companyStatusHistoryRepository
                .findFirstByCompanyIdOrderByChangedAtDescIdDesc(companyId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour l'entreprise " + companyId));
        return last.getStatusId().equals(referenceDataService.getId("activationStatuses", "ACTIVE"));
    }

    // ---------- FORMATEURS (ACTIVE / INACTIVE) ----------

    @Transactional
    public void changeTrainerStatus(Long trainerId, String statusCode) {
        changeTrainerStatus(trainerId, statusCode, null);
    }

    // Avec un commentaire (ex : "Automatic sync (Salesforce)" pour une désactivation par la synchronisation)
    @Transactional
    public void changeTrainerStatus(Long trainerId, String statusCode, String comment) {
        Short statusId = referenceDataService.getId("activationStatuses", statusCode);
        trainerStatusHistoryRepository.save(new TrainerStatusHistory(trainerId, statusId, currentAdminId(), comment));
    }

    @Transactional(readOnly = true)
    public boolean isTrainerActive(Long trainerId) {
        TrainerStatusHistory last = trainerStatusHistoryRepository
                .findFirstByTrainerIdOrderByChangedAtDescIdDesc(trainerId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour le formateur " + trainerId));
        return last.getStatusId().equals(referenceDataService.getId("activationStatuses", "ACTIVE"));
    }

    // ---------- ADMINISTRATEURS (ACTIVE / INACTIVE) ----------

    // L'auteur est l'admin connecté (null pour le système, ex : admin initial créé au démarrage)
    @Transactional
    public void changeAdminStatus(Long adminId, String statusCode) {
        Short statusId = referenceDataService.getId("activationStatuses", statusCode);
        adminStatusHistoryRepository.save(new AdminStatusHistory(adminId, statusId, currentAdminId()));
    }

    @Transactional(readOnly = true)
    public boolean isAdminActive(Long adminId) {
        AdminStatusHistory last = adminStatusHistoryRepository
                .findFirstByAdminIdOrderByChangedAtDescIdDesc(adminId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour l'admin " + adminId));
        return last.getStatusId().equals(referenceDataService.getId("activationStatuses", "ACTIVE"));
    }

    // ---------- FORMATIONS (DRAFT / PUBLISHED / ARCHIVED) ----------

    @Transactional
    public void changeTrainingStatus(Long trainingId, String statusCode) {
        Short statusId = referenceDataService.getId("trainingStatuses", statusCode);
        trainingStatusHistoryRepository.save(new TrainingStatusHistory(trainingId, statusId, currentAdminId()));
    }

    // Id du statut actuel (pour le DTO de détail)
    @Transactional(readOnly = true)
    public Short getTrainingStatusId(Long trainingId) {
        return trainingStatusHistoryRepository
                .findFirstByTrainingIdOrderByChangedAtDescIdDesc(trainingId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour la formation " + trainingId))
                .getStatusId();
    }

    // Code du statut actuel (pour les règles de gestion : "DRAFT", "PUBLISHED", "ARCHIVED")
    @Transactional(readOnly = true)
    public String getTrainingStatusCode(Long trainingId) {
        return referenceDataService.getCode("trainingStatuses", getTrainingStatusId(trainingId));
    }

    // ---------- LEARNING PATHS (DRAFT / PUBLISHED / ARCHIVED) ----------

    @Transactional
    public void changeLearningPathStatus(Long learningPathId, String statusCode) {
        Short statusId = referenceDataService.getId("learningPathStatuses", statusCode);
        learningPathStatusHistoryRepository.save(
                new LearningPathStatusHistory(learningPathId, statusId, currentAdminId()));
    }

    // Id du statut actuel
    @Transactional(readOnly = true)
    public Short getLearningPathStatusId(Long learningPathId) {
        return learningPathStatusHistoryRepository
                .findFirstByLearningPathIdOrderByChangedAtDescIdDesc(learningPathId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour le parcours " + learningPathId))
                .getStatusId();
    }

    // Code du statut actuel ("DRAFT", "PUBLISHED", "ARCHIVED")
    @Transactional(readOnly = true)
    public String getLearningPathStatusCode(Long learningPathId) {
        return referenceDataService.getCode("learningPathStatuses", getLearningPathStatusId(learningPathId));
    }

    // ---------- SESSIONS (PLANNED / IN_PROGRESS / COMPLETED / CANCELLED) ----------

    @Transactional
    public void changeSessionStatus(Long sessionId, String statusCode) {
        changeSessionStatus(sessionId, statusCode, null);
    }

    // Avec un commentaire (ex : motif d'annulation)
    @Transactional
    public void changeSessionStatus(Long sessionId, String statusCode, String comment) {
        Short statusId = referenceDataService.getId("sessionStatuses", statusCode);
        trainingSessionStatusHistoryRepository.save(
                new TrainingSessionStatusHistory(sessionId, statusId, currentAdminId(), comment));
    }

    // Code du statut actuel d'une session
    @Transactional(readOnly = true)
    public String getSessionStatusCode(Long sessionId) {
        Short statusId = trainingSessionStatusHistoryRepository
                .findFirstBySessionIdOrderByChangedAtDescIdDesc(sessionId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour la session " + sessionId))
                .getStatusId();
        return referenceDataService.getCode("sessionStatuses", statusId);
    }

    // ---------- QUIZ (GENERATED / VALIDATED) ----------

    @Transactional
    public void changeQuizStatus(Long quizId, String statusCode) {
        changeQuizStatus(quizId, statusCode, null);
    }

    // Avec un commentaire (ex : origine du quiz, "Generated by AI" ou "Created manually")
    @Transactional
    public void changeQuizStatus(Long quizId, String statusCode, String comment) {
        Short statusId = referenceDataService.getId("quizStatuses", statusCode);
        quizStatusHistoryRepository.save(new QuizStatusHistory(quizId, statusId, currentAdminId(), comment));
    }

    // Code du statut actuel d'un quiz
    @Transactional(readOnly = true)
    public String getQuizStatusCode(Long quizId) {
        Short statusId = quizStatusHistoryRepository
                .findFirstByQuizIdOrderByChangedAtDescIdDesc(quizId)
                .orElseThrow(() -> new IllegalStateException("Aucun statut pour le quiz " + quizId))
                .getStatusId();
        return referenceDataService.getCode("quizStatuses", statusId);
    }

    // ---------- HISTORIQUE COMPLET (chronologie, du plus ancien au plus récent) ----------
    // Utilisé par HistoryTimelineService pour afficher les changements de statut

    @Transactional(readOnly = true)
    public List<CompanyStatusHistory> getCompanyStatusHistory(Long companyId) {
        return companyStatusHistoryRepository.findByCompanyIdOrderByChangedAtAscIdAsc(companyId);
    }

    @Transactional(readOnly = true)
    public List<TrainerStatusHistory> getTrainerStatusHistory(Long trainerId) {
        return trainerStatusHistoryRepository.findByTrainerIdOrderByChangedAtAscIdAsc(trainerId);
    }

    @Transactional(readOnly = true)
    public List<AdminStatusHistory> getAdminStatusHistory(Long adminId) {
        return adminStatusHistoryRepository.findByAdminIdOrderByChangedAtAscIdAsc(adminId);
    }

    @Transactional(readOnly = true)
    public List<TrainingStatusHistory> getTrainingStatusHistory(Long trainingId) {
        return trainingStatusHistoryRepository.findByTrainingIdOrderByChangedAtAscIdAsc(trainingId);
    }

    @Transactional(readOnly = true)
    public List<LearningPathStatusHistory> getLearningPathStatusHistory(Long learningPathId) {
        return learningPathStatusHistoryRepository.findByLearningPathIdOrderByChangedAtAscIdAsc(learningPathId);
    }

    @Transactional(readOnly = true)
    public List<TrainingSessionStatusHistory> getSessionStatusHistory(Long sessionId) {
        return trainingSessionStatusHistoryRepository.findBySessionIdOrderByChangedAtAscIdAsc(sessionId);
    }

    // ---------- ADMIN ----------

    // L'admin connecté (null si le changement ne vient pas d'un admin)
    private Long currentAdminId() {
        return currentAdminService.getCurrentAdminId();
    }
}