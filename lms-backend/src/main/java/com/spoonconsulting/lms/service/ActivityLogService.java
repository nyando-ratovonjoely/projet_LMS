package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.activity.ActivityLogEntryDto;
import com.spoonconsulting.lms.dto.activity.ActivityLogPageDto;
import com.spoonconsulting.lms.dto.activity.ActivityLogQuery;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.ActivityLogView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.ActivityLogViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

// Journal d'activité global (lecture seule) : les filtres et la pagination sont faits par la base,
// car le journal grandit sans cesse (contrairement aux autres listes, paginées dans le navigateur).
@Service
@RequiredArgsConstructor
public class ActivityLogService {

    // Période par défaut : les 7 derniers jours (aujourd'hui compris)
    static final int DEFAULT_DAYS = 7;
    static final int DEFAULT_PAGE_SIZE = 20;
    static final int MAX_PAGE_SIZE = 100;

    // Valeurs acceptées des filtres
    static final String SYSTEM = "SYSTEM";
    private static final List<String> ACTION_KINDS = List.of("CREATED", "UPDATED", "STATUS");

    // Auteur affiché : "System" pour un passage automatique, "—" pour une autre ligne sans auteur
    static final String SYSTEM_AUTHOR = "System";
    static final String UNKNOWN_AUTHOR = "—";

    private final ActivityLogViewRepository activityLogViewRepository;

    // Une page du journal (avec la date du jour)
    @Transactional(readOnly = true)
    public ActivityLogPageDto search(ActivityLogQuery query) {
        return search(query, LocalDate.now());
    }

    // Même chose, avec la date du jour en paramètre (pour tester la période par défaut)
    @Transactional(readOnly = true)
    public ActivityLogPageDto search(ActivityLogQuery query, LocalDate today) {
        // 1. Période : par défaut les 7 derniers jours ; les deux dates sont incluses
        LocalDate to = query.to() != null ? query.to() : today;
        LocalDate from = query.from() != null ? query.from() : to.minusDays(DEFAULT_DAYS - 1);
        checkPeriod(from, to);

        // 2. Filtres (une valeur inconnue → erreur 400)
        boolean systemOnly = isSystem(query.admin());
        Long adminId = systemOnly ? null : adminIdOf(query.admin());
        String entityType = entityTypeOf(query.entityType());
        String actionKind = actionKindOf(query.action());
        String search = searchPatternOf(query.search());

        // 3. Page : la première page est 1 à l'écran, 0 pour Spring ; taille entre 1 et 100
        int page = query.page() == null || query.page() < 1 ? 1 : query.page();
        int size = pageSizeOf(query.size());
        PageRequest pageRequest = PageRequest.of(page - 1, size,
                Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "rowKey")));

        Page<ActivityLogView> result = activityLogViewRepository.search(
                startOf(from), startOf(to.plusDays(1)), adminId, systemOnly,
                TrainingSessionService.AUTOMATIC_COMMENT, entityType, actionKind, search, pageRequest);

        List<ActivityLogEntryDto> items = new ArrayList<>();
        for (ActivityLogView row : result.getContent()) {
            items.add(toDto(row));
        }
        return new ActivityLogPageDto(items, page, size, result.getTotalElements(), from, to);
    }

    // ---------- RÈGLES ----------

    // Règle : la date de début n'est pas après la date de fin
    private void checkPeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException("The start date must be on or before the end date");
        }
    }

    // Règle : un passage automatique = pas d'auteur ET le commentaire des statuts automatiques
    static boolean isAutomatic(ActivityLogView row) {
        return row.getAdminId() == null && TrainingSessionService.AUTOMATIC_COMMENT.equals(row.getDetail());
    }

    // Auteur affiché : le nom de l'admin, sinon "System" (automatique) ou "—" (ancienne action sans admin)
    static String authorOf(ActivityLogView row) {
        if (row.getAdminId() != null && row.getAdminName() != null) {
            return row.getAdminName();
        }
        return isAutomatic(row) ? SYSTEM_AUTHOR : UNKNOWN_AUTHOR;
    }

    // ---------- LECTURE DES FILTRES ----------

    private boolean isSystem(String admin) {
        return admin != null && admin.trim().equalsIgnoreCase(SYSTEM);
    }

    // Filtre admin : vide = tous les admins ; sinon un id
    private Long adminIdOf(String admin) {
        if (admin == null || admin.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(admin.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("Invalid administrator filter: " + admin);
        }
    }

    // Filtre type d'élément : une valeur de AuditedEntity
    private String entityTypeOf(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return null;
        }
        String code = entityType.trim().toUpperCase();
        for (AuditedEntity entity : AuditedEntity.values()) {
            if (entity.name().equals(code)) {
                return code;
            }
        }
        throw new BusinessException("Invalid element type: " + entityType);
    }

    // Filtre type d'action : CREATED, UPDATED ou STATUS
    private String actionKindOf(String action) {
        if (action == null || action.isBlank()) {
            return null;
        }
        String code = action.trim().toUpperCase();
        if (!ACTION_KINDS.contains(code)) {
            throw new BusinessException("Invalid action type: " + action);
        }
        return code;
    }

    // Recherche : "" = pas de recherche ; sinon "%texte%" en minuscules
    private String searchPatternOf(String search) {
        if (search == null || search.isBlank()) {
            return "";
        }
        return "%" + search.trim().toLowerCase() + "%";
    }

    // Taille de page : 20 par défaut, entre 1 et 100
    private int pageSizeOf(Integer size) {
        if (size == null) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.max(1, Math.min(size, MAX_PAGE_SIZE));
    }

    // Début d'une journée, dans le fuseau du serveur (comme pour les sessions)
    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    private ActivityLogEntryDto toDto(ActivityLogView row) {
        return new ActivityLogEntryDto(row.getRowKey(), row.getOccurredAt(), authorOf(row), isAutomatic(row),
                row.getEntityType(), row.getEntityId(), row.getEntityName(), row.getLinkId(),
                row.getActionKind(), row.getAction(), row.getDetail());
    }
}
