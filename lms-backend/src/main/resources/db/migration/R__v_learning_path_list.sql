-- Vue de la liste des learning paths :
-- parcours + statut actuel (historique) + nombre de sections, de formations,
-- durée totale, et ids des formations (pour le KPI "Formations Covered")
CREATE OR REPLACE VIEW v_learning_path_list AS
SELECT
    lp.id,
    lp.name,
    lp.description,
    cs.status_id    AS learning_path_status_id,
    cs.status_code  AS status_code,
    cs.status_label AS status_label,
    (SELECT COUNT(*)
       FROM learning_path_section s
      WHERE s.learning_path_id = lp.id) AS section_count,
    (SELECT COUNT(*)
       FROM learning_path_section s
       JOIN learning_path_section_training st ON st.learning_path_section_id = s.id
      WHERE s.learning_path_id = lp.id) AS training_count,
    (SELECT COALESCE(SUM(t.number_of_days), 0)
       FROM learning_path_section s
       JOIN learning_path_section_training st ON st.learning_path_section_id = s.id
       JOIN training t ON t.id = st.training_id
      WHERE s.learning_path_id = lp.id) AS total_days,
    lp.created_at,
    lp.updated_at,
    (SELECT string_agg(st.training_id::text, ',')
       FROM learning_path_section s
       JOIN learning_path_section_training st ON st.learning_path_section_id = s.id
      WHERE s.learning_path_id = lp.id) AS training_ids
FROM learning_path lp
JOIN v_learning_path_current_status cs ON cs.learning_path_id = lp.id;