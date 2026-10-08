-- Vue des indicateurs du dashboard : UNE seule ligne avec tous les compteurs
CREATE OR REPLACE VIEW v_dashboard_kpi AS
SELECT
    1 AS id,

    -- Formations par statut
    (SELECT COUNT(*) FROM v_training_current_status WHERE status_code = 'PUBLISHED') AS published_trainings,
    (SELECT COUNT(*) FROM v_training_current_status WHERE status_code = 'DRAFT')     AS draft_trainings,
    (SELECT COUNT(*) FROM v_training_current_status WHERE status_code = 'ARCHIVED')  AS archived_trainings,

    -- Formateurs actifs, internes et externes
    (SELECT COUNT(*)
       FROM trainer t
       JOIN v_trainer_current_status s ON s.trainer_id = t.id
       JOIN trainer_type tt ON tt.id = t.trainer_type_id
      WHERE s.status_code = 'ACTIVE' AND tt.code = 'INTERNAL') AS active_internal_trainers,
    (SELECT COUNT(*)
       FROM trainer t
       JOIN v_trainer_current_status s ON s.trainer_id = t.id
       JOIN trainer_type tt ON tt.id = t.trainer_type_id
      WHERE s.status_code = 'ACTIVE' AND tt.code = 'EXTERNAL') AS active_external_trainers,

    -- Entreprises
    (SELECT COUNT(*) FROM company) AS total_companies,
    (SELECT COUNT(*) FROM v_company_current_status WHERE status_code = 'ACTIVE') AS active_companies,

    -- Sessions non annulées, et sessions à venir ou en cours sans formateur
    (SELECT COUNT(*) FROM v_session_current_status WHERE status_code <> 'CANCELLED') AS active_sessions,
    (SELECT COUNT(*)
       FROM training_session ts
       JOIN v_session_current_status cs ON cs.training_session_id = ts.id
      WHERE cs.status_code IN ('PLANNED', 'IN_PROGRESS')
        AND NOT EXISTS (SELECT 1 FROM session_trainer st WHERE st.training_session_id = ts.id)
    ) AS sessions_without_trainer,

    -- Learning paths non archivés, et formations différentes qu'ils contiennent
    (SELECT COUNT(*) FROM v_learning_path_current_status WHERE status_code <> 'ARCHIVED') AS active_learning_paths,
    (SELECT COUNT(DISTINCT st.training_id)
       FROM learning_path_section_training st
       JOIN learning_path_section s ON s.id = st.learning_path_section_id
       JOIN v_learning_path_current_status lp ON lp.learning_path_id = s.learning_path_id
      WHERE lp.status_code <> 'ARCHIVED') AS covered_trainings;