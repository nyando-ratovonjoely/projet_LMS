-- Vue : charge de travail de chaque formateur actif
-- (formations affectées + sessions non annulées)
CREATE OR REPLACE VIEW v_dashboard_trainer_workload AS
SELECT
    w.*,
    w.training_count + w.session_count AS total_count
FROM (
    SELECT
        t.id AS trainer_id,
        t.first_name,
        t.last_name,
        (SELECT COUNT(*)
           FROM training_trainer tt
          WHERE tt.trainer_id = t.id) AS training_count,
        (SELECT COUNT(*)
           FROM session_trainer st
           JOIN v_session_current_status cs ON cs.training_session_id = st.training_session_id
          WHERE st.trainer_id = t.id AND cs.status_code <> 'CANCELLED') AS session_count
    FROM trainer t
    JOIN v_trainer_current_status ts ON ts.trainer_id = t.id
    WHERE ts.status_code = 'ACTIVE'
) w;