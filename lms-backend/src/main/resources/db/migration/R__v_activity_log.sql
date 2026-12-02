-- Journal d'activité global (lecture seule) : les deux historiques réunis, une ligne par action.
--   1. le contenu (admin_action_history) : Created / Updated, avec les NOMS des champs modifiés ;
--   2. les 7 historiques des statuts : "Ancien → Nouveau", avec le commentaire (motif, automatique…).
--      Le premier statut d'un élément est ignoré (il fait doublon avec "Created"), comme dans les fenêtres History.
-- Le nom de l'élément est calculé ici ; "System" / "—" pour l'auteur est décidé en Java (ActivityLogService).
CREATE OR REPLACE VIEW v_activity_log AS
WITH content AS (
    -- Une ligne par action (pas par champ)
    SELECT
        'C-' || h.id          AS row_key,
        h.action_date         AS occurred_at,
        h.admin_id,
        h.entity_name         AS entity_type,
        h.entity_id,
        CASE act.code WHEN 'CREATE' THEN 'CREATED' WHEN 'UPDATE' THEN 'UPDATED' ELSE act.code END AS action_kind,
        CASE act.code WHEN 'CREATE' THEN 'Created' WHEN 'UPDATE' THEN 'Updated' ELSE act.label END AS action,
        -- Modification : les noms des champs modifiés, triés (pas les valeurs)
        CASE WHEN act.code = 'UPDATE' THEN
            (SELECT string_agg(fc.field_name, ', ' ORDER BY fc.field_name)
             FROM admin_action_field_change fc
             WHERE fc.admin_action_history_id = h.id)
        END                   AS detail
    FROM admin_action_history h
    JOIN action_type act ON act.id = h.action_type_id
),
status_rows AS (
    -- Les 7 historiques des statuts, mis au même format (admin_id = l'auteur du changement)
    SELECT 'COMPANY' AS entity_type, h.company_id AS entity_id, h.id AS row_id, s.label AS status_label,
           h.admin_id, h.changed_at, h.comment
    FROM company_status_history h JOIN activation_status s ON s.id = h.activation_status_id
    UNION ALL
    SELECT 'TRAINER', h.trainer_id, h.id, s.label, h.admin_id, h.changed_at, h.comment
    FROM trainer_status_history h JOIN activation_status s ON s.id = h.activation_status_id
    UNION ALL
    SELECT 'TRAINING', h.training_id, h.id, s.label, h.admin_id, h.changed_at, h.comment
    FROM training_status_history h JOIN training_status s ON s.id = h.training_status_id
    UNION ALL
    SELECT 'LEARNING_PATH', h.learning_path_id, h.id, s.label, h.admin_id, h.changed_at, h.comment
    FROM learning_path_status_history h JOIN learning_path_status s ON s.id = h.learning_path_status_id
    UNION ALL
    SELECT 'TRAINING_SESSION', h.training_session_id, h.id, s.label, h.admin_id, h.changed_at, h.comment
    FROM training_session_status_history h JOIN session_status s ON s.id = h.session_status_id
    UNION ALL
    SELECT 'QUIZ', h.quiz_id, h.id, s.label, h.admin_id, h.changed_at, h.comment
    FROM quiz_status_history h JOIN quiz_status s ON s.id = h.quiz_status_id
    UNION ALL
    -- Admins : l'auteur est changed_by_admin_id (admin_id = l'admin concerné)
    SELECT 'ADMIN', h.admin_id, h.id, s.label, h.changed_by_admin_id, h.changed_at, h.comment
    FROM admin_status_history h JOIN activation_status s ON s.id = h.activation_status_id
),
status_changes AS (
    -- Statut précédent du même élément (null pour le premier statut)
    SELECT r.*,
           LAG(r.status_label) OVER (PARTITION BY r.entity_type, r.entity_id
                                     ORDER BY r.changed_at, r.row_id) AS previous_label
    FROM status_rows r
),
activity AS (
    SELECT row_key, occurred_at, admin_id, entity_type, entity_id, action_kind, action, detail
    FROM content
    UNION ALL
    SELECT 'S-' || entity_type || '-' || row_id, changed_at, admin_id, entity_type, entity_id,
           'STATUS', previous_label || ' → ' || status_label, comment
    FROM status_changes
    WHERE previous_label IS NOT NULL
)
SELECT
    a.row_key,
    a.occurred_at,
    a.admin_id,
    ad.first_name || ' ' || ad.last_name AS admin_name,
    a.entity_type,
    a.entity_id,
    -- Nom de l'élément (null s'il n'existe plus)
    CASE a.entity_type
        WHEN 'COMPANY'          THEN c.name
        WHEN 'TRAINER'          THEN tr.first_name || ' ' || tr.last_name
        WHEN 'TRAINING'         THEN t.title
        WHEN 'LEARNING_PATH'    THEN lp.name
        WHEN 'TRAINING_SESSION' THEN st.title || ' (' || to_char(ts.start_date, 'DD Mon YYYY')
                                     || CASE WHEN ts.end_date <> ts.start_date
                                             THEN ' – ' || to_char(ts.end_date, 'DD Mon YYYY') ELSE '' END
                                     || ')'
        WHEN 'QUIZ'             THEN qt.title
        WHEN 'ADMIN'            THEN adm.email
    END AS entity_name,
    -- Id utilisé pour le lien du frontend : la formation pour une session ou un quiz
    CASE a.entity_type
        WHEN 'TRAINING_SESSION' THEN ts.training_id
        WHEN 'QUIZ'             THEN q.training_id
        ELSE a.entity_id
    END AS link_id,
    a.action_kind,
    a.action,
    a.detail
FROM activity a
LEFT JOIN admin ad             ON ad.id = a.admin_id
LEFT JOIN company c            ON a.entity_type = 'COMPANY'          AND c.id = a.entity_id
LEFT JOIN trainer tr           ON a.entity_type = 'TRAINER'          AND tr.id = a.entity_id
LEFT JOIN training t           ON a.entity_type = 'TRAINING'         AND t.id = a.entity_id
LEFT JOIN learning_path lp     ON a.entity_type = 'LEARNING_PATH'    AND lp.id = a.entity_id
LEFT JOIN training_session ts  ON a.entity_type = 'TRAINING_SESSION' AND ts.id = a.entity_id
LEFT JOIN training st          ON st.id = ts.training_id
LEFT JOIN quiz q               ON a.entity_type = 'QUIZ'             AND q.id = a.entity_id
LEFT JOIN training qt          ON qt.id = q.training_id
LEFT JOIN admin adm            ON a.entity_type = 'ADMIN'            AND adm.id = a.entity_id;
