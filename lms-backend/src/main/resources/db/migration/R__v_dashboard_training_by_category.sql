-- Vue : nombre de formations non archivées par catégorie
CREATE OR REPLACE VIEW v_dashboard_training_by_category AS
SELECT
    tc.id    AS category_id,
    tc.label AS category_label,
    COUNT(cs.training_id) FILTER (WHERE cs.status_code <> 'ARCHIVED') AS training_count
FROM training_category tc
LEFT JOIN training t                   ON t.category_id = tc.id
LEFT JOIN v_training_current_status cs ON cs.training_id = t.id
GROUP BY tc.id, tc.label;