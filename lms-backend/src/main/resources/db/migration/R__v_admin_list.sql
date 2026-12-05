-- Vue de la liste des administrateurs : admin + statut actuel (lu dans l'historique)
-- (le rôle et le mot de passe ne sont pas affichés)
CREATE OR REPLACE VIEW v_admin_list AS
SELECT
    a.id,
    a.first_name,
    a.last_name,
    a.email,
    s.status_code,
    s.status_label,
    a.created_at
FROM admin a
JOIN v_admin_current_status s ON s.admin_id = a.id;
