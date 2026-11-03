package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.SessionListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SessionListViewRepository extends JpaRepository<SessionListView, Long> {

    // Toutes les sessions, de la plus lointaine à la plus ancienne (date de début)
    List<SessionListView> findAllByOrderByStartDateDesc();

    // Les 5 prochaines sessions planifiées (à partir d'une date)
    List<SessionListView> findTop5ByStartDateGreaterThanEqualAndStatusCodeOrderByStartDateAsc(
            LocalDate date, String statusCode);

    // Les 4 premières sessions sans formateur, parmi certains statuts
    List<SessionListView> findTop4ByTrainerCountAndStatusCodeInOrderByStartDateAsc(
            Long trainerCount, List<String> statusCodes);

    // Une formation a-t-elle des sessions parmi certains statuts ? (ex : PLANNED, IN_PROGRESS)
    boolean existsByTrainingIdAndStatusCodeIn(Long trainingId, List<String> statusCodes);

    // Certaines sessions (par leurs ids), les plus récentes et à venir en premier (fiche d'un formateur)
    List<SessionListView> findByIdInOrderByStartDateDesc(List<Long> ids);

    // Les sessions d'un statut (ex : PLANNED), pour les statuts automatiques
    List<SessionListView> findByStatusCode(String statusCode);

    // Export Excel : sessions parmi certains statuts, pas encore terminées (fin >= date),
    // triées par date de début puis par titre de la formation
    List<SessionListView> findByStatusCodeInAndEndDateGreaterThanEqualOrderByStartDateAscTrainingTitleAsc(
            List<String> statusCodes, LocalDate date);
}