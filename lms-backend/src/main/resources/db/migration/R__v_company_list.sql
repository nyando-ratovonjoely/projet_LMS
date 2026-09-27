-- Vue de la liste des entreprises :
-- entreprise + nom du pays + nombre de formateurs rattachés
CREATE OR REPLACE VIEW v_company_list AS
SELECT
    c.id,
    c.name,
    c.email,
    c.phone,
    c.country_id,
    co.name AS country_name,
    c.is_active,
    (SELECT COUNT(*) FROM trainer t WHERE t.company_id = c.id) AS trainer_count,
    c.created_at,
    c.address
FROM company c
JOIN country co ON co.id = c.country_id;