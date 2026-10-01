-- Vue du catalogue des formations :
-- formation + libellés (catégorie, statut, niveau, mode) + rôles cibles + nombre de modules
CREATE OR REPLACE VIEW v_training_list AS
SELECT
    t.id,
    t.title,
    t.description,
    t.number_of_days,
    t.category_id,
    tc.label AS category_label,
    t.training_status_id,
    ts.code  AS status_code,
    ts.label AS status_label,
    tl.label AS level_label,
    dm.label AS delivery_mode_label,
    (SELECT string_agg(tr.label, '|' ORDER BY tr.id)
       FROM training_target_role ttr
       JOIN target_role tr ON tr.id = ttr.target_role_id
      WHERE ttr.training_id = t.id) AS target_roles,
    (SELECT COUNT(*) FROM module m WHERE m.training_id = t.id) AS module_count,
    t.created_at,
    t.updated_at
FROM training t
JOIN training_category tc ON tc.id = t.category_id
JOIN training_status ts   ON ts.id = t.training_status_id
JOIN training_level tl    ON tl.id = t.level_id
JOIN delivery_mode dm     ON dm.id = t.delivery_mode_id;