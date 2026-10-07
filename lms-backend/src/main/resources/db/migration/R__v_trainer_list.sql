-- Vue de la liste des formateurs :
-- formateur + type + pays + entreprise (si externe) + statut actuel (lu dans l'historique)
CREATE OR REPLACE VIEW v_trainer_list AS
SELECT
    t.id,
    t.first_name,
    t.last_name,
    t.email,
    t.phone,
    t.specialty,
    (ts.status_code = 'ACTIVE') AS is_active,
    tt.code          AS trainer_type_code,
    tt.label         AS trainer_type_label,
    t.country_id,
    co.name          AS country_name,
    co.abbreviation  AS country_code,
    t.company_id,
    c.name           AS company_name,
    c.email          AS company_email,
    t.salesforce_employee_id,
    t.created_at
FROM trainer t
JOIN trainer_type tt             ON tt.id = t.trainer_type_id
JOIN country co                  ON co.id = t.country_id
JOIN v_trainer_current_status ts ON ts.trainer_id = t.id
LEFT JOIN company c              ON c.id = t.company_id;