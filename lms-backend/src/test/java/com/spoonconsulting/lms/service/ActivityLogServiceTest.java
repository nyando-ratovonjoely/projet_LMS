package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.activity.ActivityLogEntryDto;
import com.spoonconsulting.lms.dto.activity.ActivityLogPageDto;
import com.spoonconsulting.lms.dto.activity.ActivityLogQuery;
import com.spoonconsulting.lms.entity.view.ActivityLogView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.ActivityLogViewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires du journal d'activité, SANS base de données (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class ActivityLogServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final String AUTOMATIC = TrainingSessionService.AUTOMATIC_COMMENT;

    @Mock private ActivityLogViewRepository activityLogViewRepository;

    @InjectMocks private ActivityLogService activityLogService;

    // Début d'une journée, dans le fuseau du serveur (comme le service)
    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    // Filtres : seulement ceux donnés, les autres null
    private static ActivityLogQuery query(String admin, String entityType, String action,
                                          LocalDate from, LocalDate to, String search) {
        return new ActivityLogQuery(admin, entityType, action, from, to, search, null, null);
    }

    // La base renvoie ces lignes (et ce total)
    private void givenRows(long total, ActivityLogView... rows) {
        when(activityLogViewRepository.search(any(), any(), any(), anyBoolean(), any(), any(), any(), any(), any()))
                .thenAnswer(invocation -> new PageImpl<>(List.of(rows), invocation.getArgument(8), total));
    }

    // Une ligne de la vue (lenient : toutes les colonnes ne sont pas lues dans chaque test)
    private static ActivityLogView row(Long adminId, String adminName, String detail) {
        ActivityLogView view = mock(ActivityLogView.class);
        lenient().when(view.getAdminId()).thenReturn(adminId);
        lenient().when(view.getAdminName()).thenReturn(adminName);
        lenient().when(view.getDetail()).thenReturn(detail);
        return view;
    }

    // ---------- PÉRIODE ----------

    // Sans dates : les 7 derniers jours, aujourd'hui compris (du 26/11 0 h au 03/12 0 h)
    @Test
    void noPeriod_isTheLast7Days() {
        givenRows(0);

        ActivityLogPageDto page = activityLogService.search(query(null, null, null, null, null, null), TODAY);

        assertEquals(LocalDate.of(2026, 11, 26), page.from());
        assertEquals(TODAY, page.to());
        verify(activityLogViewRepository).search(eq(startOf(LocalDate.of(2026, 11, 26))),
                eq(startOf(LocalDate.of(2026, 12, 3))), isNull(), eq(false), eq(AUTOMATIC),
                isNull(), isNull(), eq(""), any());
    }

    // Une période donnée : la date de fin est incluse (jusqu'au lendemain 0 h)
    @Test
    void givenPeriod_includesBothDays() {
        givenRows(0);

        activityLogService.search(query(null, null, null,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null), TODAY);

        verify(activityLogViewRepository).search(eq(startOf(LocalDate.of(2026, 11, 1))),
                eq(startOf(LocalDate.of(2026, 12, 1))), any(), anyBoolean(), any(), any(), any(), any(), any());
    }

    // Règle : la date de début ne peut pas être après la date de fin
    @Test
    void startAfterEnd_isRefused() {
        BusinessException error = assertThrows(BusinessException.class, () -> activityLogService.search(
                query(null, null, null, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1), null), TODAY));

        assertEquals("The start date must be on or before the end date", error.getMessage());
        verify(activityLogViewRepository, never())
                .search(any(), any(), any(), anyBoolean(), any(), any(), any(), any(), any());
    }

    // ---------- FILTRES ----------

    // Admin, type d'élément, type d'action et recherche sont transmis (majuscules et espaces corrigés)
    @Test
    void filters_arePassedToTheQuery() {
        givenRows(0);

        activityLogService.search(query("3", "training", "updated", null, null, "  Flow "), TODAY);

        verify(activityLogViewRepository).search(any(), any(), eq(3L), eq(false), eq(AUTOMATIC),
                eq("TRAINING"), eq("UPDATED"), eq("%flow%"), any());
    }

    // Filtre "System" : seulement les passages automatiques (pas d'admin précis)
    @Test
    void systemFilter_asksOnlyAutomaticRows() {
        givenRows(0);

        activityLogService.search(query("SYSTEM", null, "STATUS", null, null, null), TODAY);

        verify(activityLogViewRepository).search(any(), any(), isNull(), eq(true), eq(AUTOMATIC),
                isNull(), eq("STATUS"), eq(""), any());
    }

    // Une valeur de filtre inconnue → erreur 400
    @Test
    void unknownFilterValues_areRefused() {
        assertThrows(BusinessException.class,
                () -> activityLogService.search(query("abc", null, null, null, null, null), TODAY));
        assertThrows(BusinessException.class,
                () -> activityLogService.search(query(null, "ROOM", null, null, null, null), TODAY));
        assertThrows(BusinessException.class,
                () -> activityLogService.search(query(null, null, "DELETED", null, null, null), TODAY));
    }

    // ---------- AUTEUR ----------

    // "System" seulement pour un passage automatique ; "—" pour une autre ligne sans auteur
    @Test
    void author_isAdminNameOrSystemOrDash() {
        givenRows(3,
                row(1L, "Ny Ando Ratovonjoely", "title, outline"),
                row(null, null, AUTOMATIC),
                row(null, null, null));

        List<ActivityLogEntryDto> items =
                activityLogService.search(query(null, null, null, null, null, null), TODAY).items();

        assertEquals("Ny Ando Ratovonjoely", items.get(0).author());
        assertFalse(items.get(0).system());
        assertEquals("System", items.get(1).author());
        assertTrue(items.get(1).system());
        assertEquals("—", items.get(2).author());
        assertFalse(items.get(2).system());
    }

    // ---------- PAGINATION ----------

    // Page 2 à l'écran = page 1 pour Spring ; taille limitée à 100 ; le total vient de la base
    @Test
    void pagination_convertsPageAndLimitsSize() {
        givenRows(250);

        ActivityLogPageDto page = activityLogService.search(
                new ActivityLogQuery(null, null, null, null, null, null, 2, 500), TODAY);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(activityLogViewRepository).search(any(), any(), any(), anyBoolean(), any(), any(), any(), any(),
                pageable.capture());
        assertEquals(1, pageable.getValue().getPageNumber());
        assertEquals(100, pageable.getValue().getPageSize());
        assertEquals(2, page.page());
        assertEquals(100, page.size());
        assertEquals(250, page.total());
    }

    // Sans page ni taille : page 1, 20 lignes, triées par date décroissante
    @Test
    void pagination_defaultsToFirstPageOf20SortedByDate() {
        givenRows(0);

        ActivityLogPageDto page = activityLogService.search(query(null, null, null, null, null, null), TODAY);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(activityLogViewRepository).search(any(), any(), any(), anyBoolean(), any(), any(), any(), any(),
                pageable.capture());
        assertEquals(PageRequest.of(0, 20).getPageNumber(), pageable.getValue().getPageNumber());
        assertEquals(20, pageable.getValue().getPageSize());
        assertTrue(pageable.getValue().getSort().getOrderFor("occurredAt").isDescending());
        assertEquals(1, page.page());
    }
}
