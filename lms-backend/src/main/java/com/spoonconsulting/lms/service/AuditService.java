package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.history.HistoryDto;
import com.spoonconsulting.lms.entity.AdminActionHistory;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.AdminActionHistoryView;
import com.spoonconsulting.lms.entity.view.ReferenceDataView;
import com.spoonconsulting.lms.repository.AdminActionHistoryRepository;
import com.spoonconsulting.lms.repository.AdminActionHistoryViewRepository;
import com.spoonconsulting.lms.repository.ReferenceDataViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AdminActionHistoryRepository historyRepository;
    private final AdminActionHistoryViewRepository historyViewRepository;
    private final ReferenceDataViewRepository referenceDataViewRepository;

    // Création : on enregistre toutes les valeurs de départ
    @Transactional
    public void logCreate(AuditedEntity entity, Long entityId, Map<String, String> newValues) {
        AdminActionHistory history = newHistory("CREATE", entity, entityId);
        for (String field : newValues.keySet()) {
            String value = newValues.get(field);
            if (value != null) {
                history.addFieldChange(field, null, value);
            }
        }
        historyRepository.save(history);
    }

    // Modification : on enregistre seulement les champs qui ont changé
    @Transactional
    public void logUpdate(AuditedEntity entity, Long entityId,
                          Map<String, String> oldValues, Map<String, String> newValues) {
        AdminActionHistory history = newHistory("UPDATE", entity, entityId);
        for (String field : newValues.keySet()) {
            String oldValue = oldValues.get(field);
            String newValue = newValues.get(field);
            if (!Objects.equals(oldValue, newValue)) {
                history.addFieldChange(field, oldValue, newValue);
            }
        }
        // Champs qui existaient avant mais plus après (ex : identifiant fiscal supprimé)
        for (String field : oldValues.keySet()) {
            if (!newValues.containsKey(field)) {
                history.addFieldChange(field, oldValues.get(field), null);
            }
        }
        // Si rien n'a changé, on n'enregistre rien
        if (!history.getFieldChanges().isEmpty()) {
            historyRepository.save(history);
        }
    }

    // Suppression : on garde la trace des dernières valeurs
    @Transactional
    public void logDelete(AuditedEntity entity, Long entityId, Map<String, String> oldValues) {
        AdminActionHistory history = newHistory("DELETE", entity, entityId);
        for (String field : oldValues.keySet()) {
            String value = oldValues.get(field);
            if (value != null) {
                history.addFieldChange(field, value, null);
            }
        }
        historyRepository.save(history);
    }

    // Lecture de l'historique d'un élément (via la vue v_admin_action_history)
    @Transactional(readOnly = true)
    public List<HistoryDto> getHistory(AuditedEntity entity, Long entityId) {
        List<HistoryDto> result = new ArrayList<>();
        for (AdminActionHistoryView row : historyViewRepository
                .findByEntityNameAndEntityIdOrderByActionIdDescIdAsc(entity.name(), entityId)) {
            result.add(HistoryDto.from(row));
        }
        return result;
    }

    // Convertit une valeur en texte pour l'historique (null reste null)
    public static String str(Object value) {
        return value == null ? null : value.toString();
    }

    // Prépare une nouvelle action d'historique
    private AdminActionHistory newHistory(String actionCode, AuditedEntity entity, Long entityId) {
        ReferenceDataView actionType = referenceDataViewRepository
                .findByRefTypeAndCode("actionTypes", actionCode)
                .orElseThrow(() -> new IllegalStateException("Type d'action inconnu : " + actionCode));

        Long adminId = null; // À remplacer par l'admin connecté (étape authentification)

        return new AdminActionHistory(adminId, actionType.getRefId(), entity.name(), entityId);
    }
}