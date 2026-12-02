package com.spoonconsulting.lms;

import com.spoonconsulting.lms.entity.view.ActivityLogView;
import com.spoonconsulting.lms.repository.ActivityLogViewRepository;
import com.spoonconsulting.lms.service.TrainingSessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Test de la vue SQL v_activity_log et de la requête du journal, sur la VRAIE base locale
// (comme LmsBackendApplicationTests). Lecture seule : ce test n'écrit rien.
// Les vérifications restent vraies quel que soit le contenu de la base (même vide).
@SpringBootTest
class ActivityLogViewTest {

    private static final Instant FROM = Instant.parse("2000-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2100-01-01T00:00:00Z");
    private static final String AUTOMATIC = TrainingSessionService.AUTOMATIC_COMMENT;
    private static final PageRequest FIRST_200 = PageRequest.of(0, 200,
            Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "rowKey")));

    @Autowired private ActivityLogViewRepository repository;

    private List<ActivityLogView> search(Long adminId, boolean systemOnly, String entityType,
                                         String actionKind, String search) {
        return repository.search(FROM, TO, adminId, systemOnly, AUTOMATIC, entityType, actionKind, search, FIRST_200)
                .getContent();
    }

    // Sans filtre : lignes complètes, de la plus récente à la plus ancienne
    @Test
    void allRows_areCompleteAndSortedByDateDescending() {
        List<ActivityLogView> rows = search(null, false, null, null, "");

        for (int i = 0; i < rows.size(); i++) {
            ActivityLogView row = rows.get(i);
            assertNotNull(row.getOccurredAt());
            assertNotNull(row.getEntityType());
            assertNotNull(row.getEntityId());
            assertNotNull(row.getActionKind());
            assertNotNull(row.getAction());
            if (i > 0) {
                assertFalse(row.getOccurredAt().isAfter(rows.get(i - 1).getOccurredAt()));
            }
            // Un changement de statut s'affiche "Ancien → Nouveau"
            if ("STATUS".equals(row.getActionKind())) {
                assertTrue(row.getAction().contains(" → "));
            }
        }
    }

    // Chaque filtre ne garde que les lignes qui lui correspondent
    @Test
    void filters_keepOnlyMatchingRows() {
        for (String type : List.of("COMPANY", "TRAINER", "TRAINING", "LEARNING_PATH", "TRAINING_SESSION", "QUIZ", "ADMIN")) {
            for (ActivityLogView row : search(null, false, type, null, "")) {
                assertEquals(type, row.getEntityType());
            }
        }
        for (String kind : List.of("CREATED", "UPDATED", "STATUS")) {
            for (ActivityLogView row : search(null, false, null, kind, "")) {
                assertEquals(kind, row.getActionKind());
            }
        }
        for (ActivityLogView row : search(null, true, null, null, "")) {
            assertNull(row.getAdminId());
            assertEquals(AUTOMATIC, row.getDetail());
        }
        for (ActivityLogView row : search(null, false, null, null, "%a%")) {
            assertTrue(row.getEntityName().toLowerCase().contains("a"));
        }
        // Un admin qui n'existe pas : aucune ligne
        assertTrue(search(-1L, false, null, null, "").isEmpty());
    }
}
