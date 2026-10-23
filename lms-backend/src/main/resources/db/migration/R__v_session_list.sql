-- Vue de la liste des sessions :
-- session + formation + mode + lieu + statut actuel (historique) + formateurs
-- + commentaire du dernier changement de statut (ex : motif d'annulation)
CREATE OR REPLACE VIEW v_session_list AS
SELECT
    s.id,
    s.training_id,
    t.title          AS training_title,
    s.start_date,
    s.end_date,
    s.delivery_mode_id,
    dm.code          AS delivery_mode_code,
    dm.label         AS delivery_mode_label,
    s.max_participants,
    s.meeting_link,
    s.country_id,
    co.name          AS country_name,
    s.room_id,
    r.name           AS room_name,
    cs.status_id     AS session_status_id,
    cs.status_code   AS status_code,
    cs.status_label  AS status_label,
    (SELECT COUNT(*)
       FROM session_trainer st
      WHERE st.training_session_id = s.id) AS trainer_count,
    (SELECT string_agg(tr.first_name || ' ' || tr.last_name, '|' ORDER BY tr.last_name, tr.first_name)
       FROM session_trainer st
       JOIN trainer tr ON tr.id = st.trainer_id
      WHERE st.training_session_id = s.id) AS trainer_names,
    s.created_at,
    s.updated_at,
    (SELECT h.comment
       FROM training_session_status_history h
      WHERE h.training_session_id = s.id
      ORDER BY h.changed_at DESC, h.id DESC
      LIMIT 1) AS status_comment
FROM training_session s
JOIN training t                  ON t.id = s.training_id
JOIN delivery_mode dm            ON dm.id = s.delivery_mode_id
JOIN v_session_current_status cs ON cs.training_session_id = s.id
LEFT JOIN country co             ON co.id = s.country_id
LEFT JOIN room r                 ON r.id = s.room_id;