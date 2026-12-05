package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.history.HistoryDto;
import com.spoonconsulting.lms.dto.history.TimelineEntryDto;
import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.status.AdminStatusHistory;
import com.spoonconsulting.lms.entity.status.CompanyStatusHistory;
import com.spoonconsulting.lms.entity.status.LearningPathStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainerStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingSessionStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingStatusHistory;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.LearningPathRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Historique simple d'un élément : une ligne par action.
// Il fusionne les deux historiques : le contenu (AuditService) et les statuts (StatusHistoryService).
// Éléments : formation, session, learning path, et entreprise / formateur / admin (statuts seulement côté écran).
@Service
@RequiredArgsConstructor
public class HistoryTimelineService {

    // Noms des actions affichées (textes de l'interface, définis une seule fois)
    private static final String CREATED = "Created";
    private static final String UPDATED = "Updated";
    private static final String PUBLISHED = "Published";
    private static final String REPUBLISHED = "Republished";
    private static final String ARCHIVED = "Archived";
    private static final String BACK_TO_DRAFT = "Back to draft";
    private static final String STARTED = "Started";
    private static final String COMPLETED = "Completed";
    private static final String CANCELLED = "Cancelled";
    private static final String REPLANNED = "Replanned";
    private static final String DEACTIVATED = "Deactivated";
    private static final String REACTIVATED = "Reactivated";

    // Nom affiché pour l'auteur
    private static final String SYSTEM = "System";
    private static final String UNKNOWN_ADMIN = "—";

    private final AuditService auditService;
    private final StatusHistoryService statusHistoryService;
    private final ReferenceDataService referenceDataService;
    private final AdminRepository adminRepository;
    private final CompanyRepository companyRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final LearningPathRepository learningPathRepository;
    private final TrainingSessionRepository trainingSessionRepository;

    // Une ligne d'historique des statuts, quel que soit l'élément (les tables ont les mêmes colonnes)
    private record StatusRow(Instant changedAt, Short statusId, Long adminId, String comment) {
    }

    // Chronologie de l'élément, la plus récente action en haut
    @Transactional(readOnly = true)
    public List<TimelineEntryDto> getTimeline(AuditedEntity entity, Long entityId) {
        checkExists(entity, entityId);   // erreur 400 si l'élément n'est pas pris en charge, 404 s'il n'existe pas

        List<TimelineEntryDto> entries = new ArrayList<>();
        entries.addAll(contentEntries(entity, entityId));
        entries.addAll(statusEntries(entity, entityId));

        // Date décroissante ; List.sort est stable : à date égale, l'ordre d'ajout est gardé
        entries.sort(Comparator.comparing(TimelineEntryDto::date).reversed());
        return entries;
    }

    // ---------- CONTENU (admin_action_history) ----------

    // Une ligne par action : les champs d'une même action (même actionId) sont regroupés
    private List<TimelineEntryDto> contentEntries(AuditedEntity entity, Long entityId) {
        List<TimelineEntryDto> result = new ArrayList<>();
        Long currentActionId = null;
        List<String> fields = null;

        // La vue renvoie les actions de la plus récente à la plus ancienne, champ par champ
        for (HistoryDto row : auditService.getHistory(entity, entityId)) {
            if (!row.actionId().equals(currentActionId)) {
                currentActionId = row.actionId();
                fields = new ArrayList<>();
                String action = contentAction(row);
                String admin = row.adminName() != null ? row.adminName() : UNKNOWN_ADMIN;
                // Pour une création, pas de détail : la liste des champs reste vide
                result.add(new TimelineEntryDto(row.actionDate(), admin, action,
                        CREATED.equals(action) ? List.of() : fields, null, null, null));
            }
            fields.add(row.fieldName());
        }
        return result;
    }

    // Règle : nom de l'action sur le contenu (CREATE → Created, UPDATE → Updated)
    private String contentAction(HistoryDto row) {
        if ("CREATE".equals(row.actionCode())) {
            return CREATED;
        }
        if ("UPDATE".equals(row.actionCode())) {
            return UPDATED;
        }
        return row.actionLabel();
    }

    // ---------- STATUTS (lus par StatusHistoryService) ----------

    // Un changement de statut = une ligne "Ancien → Nouveau" ; le premier statut (création) est ignoré
    private List<TimelineEntryDto> statusEntries(AuditedEntity entity, Long entityId) {
        String refType = statusRefType(entity);
        List<StatusRow> rows = statusRows(entity, entityId);

        List<TimelineEntryDto> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            StatusRow previous = rows.get(i - 1);
            StatusRow row = rows.get(i);
            String fromCode = referenceDataService.getCode(refType, previous.statusId());
            String toCode = referenceDataService.getCode(refType, row.statusId());

            String action = statusAction(entity, fromCode, toCode);
            String reason = CANCELLED.equals(action) ? row.comment() : null;
            result.add(new TimelineEntryDto(row.changedAt(), statusAdminName(row), action, List.of(),
                    referenceDataService.getLabel(refType, previous.statusId()),
                    referenceDataService.getLabel(refType, row.statusId()), reason));
        }
        // Du plus récent au plus ancien, comme le contenu (ordre stable pour le tri final)
        Collections.reverse(result);
        return result;
    }

    // Historique des statuts de l'élément (du plus ancien au plus récent), mis au même format
    private List<StatusRow> statusRows(AuditedEntity entity, Long entityId) {
        List<StatusRow> rows = new ArrayList<>();
        switch (entity) {
            case COMPANY:
                for (CompanyStatusHistory h : statusHistoryService.getCompanyStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getAdminId(), h.getComment()));
                }
                break;
            case TRAINER:
                for (TrainerStatusHistory h : statusHistoryService.getTrainerStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getAdminId(), h.getComment()));
                }
                break;
            case ADMIN:
                // Pour un admin, l'auteur du changement est changed_by_admin_id (admin_id = l'admin concerné)
                for (AdminStatusHistory h : statusHistoryService.getAdminStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getChangedByAdminId(), h.getComment()));
                }
                break;
            case TRAINING:
                for (TrainingStatusHistory h : statusHistoryService.getTrainingStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getAdminId(), h.getComment()));
                }
                break;
            case LEARNING_PATH:
                for (LearningPathStatusHistory h : statusHistoryService.getLearningPathStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getAdminId(), h.getComment()));
                }
                break;
            default:   // TRAINING_SESSION
                for (TrainingSessionStatusHistory h : statusHistoryService.getSessionStatusHistory(entityId)) {
                    rows.add(new StatusRow(h.getChangedAt(), h.getStatusId(), h.getAdminId(), h.getComment()));
                }
        }
        return rows;
    }

    // Règle : nom de l'action selon l'élément et le nouveau statut
    private String statusAction(AuditedEntity entity, String fromCode, String toCode) {
        if (entity == AuditedEntity.COMPANY || entity == AuditedEntity.TRAINER || entity == AuditedEntity.ADMIN) {
            return "INACTIVE".equals(toCode) ? DEACTIVATED : REACTIVATED;
        }
        if (entity == AuditedEntity.TRAINING_SESSION) {
            switch (toCode) {
                case "IN_PROGRESS": return STARTED;
                case "COMPLETED": return COMPLETED;
                case "CANCELLED": return CANCELLED;
                case "PLANNED": return REPLANNED;
                default: return toCode;
            }
        }
        // Formation ou learning path
        switch (toCode) {
            case "PUBLISHED": return "ARCHIVED".equals(fromCode) ? REPUBLISHED : PUBLISHED;
            case "ARCHIVED": return ARCHIVED;
            case "DRAFT": return BACK_TO_DRAFT;
            default: return toCode;
        }
    }

    // Règle : auteur d'un changement de statut ("System" pour un changement automatique)
    private String statusAdminName(StatusRow row) {
        if (row.adminId() == null) {
            return TrainingSessionService.AUTOMATIC_COMMENT.equals(row.comment()) ? SYSTEM : UNKNOWN_ADMIN;
        }
        Optional<Admin> admin = adminRepository.findById(row.adminId());
        return admin.isPresent() ? admin.get().getFirstName() + " " + admin.get().getLastName() : UNKNOWN_ADMIN;
    }

    // Liste de référence des statuts de l'élément
    private String statusRefType(AuditedEntity entity) {
        switch (entity) {
            case COMPANY:
            case TRAINER:
            case ADMIN:
                return "activationStatuses";
            case TRAINING:
                return "trainingStatuses";
            case LEARNING_PATH:
                return "learningPathStatuses";
            default:   // TRAINING_SESSION
                return "sessionStatuses";
        }
    }

    // ---------- RÈGLE ----------

    // Règle : l'élément doit être pris en charge (sinon 400) et exister (sinon 404)
    private void checkExists(AuditedEntity entity, Long entityId) {
        boolean exists;
        switch (entity) {
            case COMPANY: exists = companyRepository.existsById(entityId); break;
            case TRAINER: exists = trainerRepository.existsById(entityId); break;
            case TRAINING: exists = trainingRepository.existsById(entityId); break;
            case LEARNING_PATH: exists = learningPathRepository.existsById(entityId); break;
            case TRAINING_SESSION: exists = trainingSessionRepository.existsById(entityId); break;
            case ADMIN: exists = adminRepository.existsById(entityId); break;
            default: throw new BusinessException("History timeline is not available for this element");
        }
        if (!exists) {
            throw new ResourceNotFoundException(entity.name(), entityId);
        }
    }
}
