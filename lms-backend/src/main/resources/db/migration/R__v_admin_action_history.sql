-- Vue de lecture de l'historique : une ligne par champ modifié,
-- avec le type d'action et le nom de l'admin
CREATE OR REPLACE VIEW v_admin_action_history AS
SELECT
    fc.id                               AS id,
    h.id                                AS action_id,
    h.action_date,
    act.code                            AS action_code,
    act.label                           AS action_label,
    h.entity_name,
    h.entity_id,
    h.admin_id,
    a.first_name || ' ' || a.last_name  AS admin_name,
    fc.field_name,
    fc.old_value,
    fc.new_value
FROM admin_action_history h
JOIN action_type act ON act.id = h.action_type_id
LEFT JOIN admin a ON a.id = h.admin_id
JOIN admin_action_field_change fc ON fc.admin_action_history_id = h.id;