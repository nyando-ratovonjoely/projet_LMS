-- =====================================================================
-- NETTOYAGE DES DONNÉES — LMS Spoon Consulting
-- =====================================================================
-- Supprime toutes les données "métier" pour pouvoir recharger les données de démonstration.
-- NE TOUCHE PAS à :
--   - la structure (tables, vues, migrations Flyway) ;
--   - les données de référence (pays, types, catégories, statuts, compétences, salles…) ;
--   - les administrateurs (table admin, leur historique des statuts et leur historique de création) ;
--   - les formateurs INTERNES importés depuis Salesforce (avec leur historique).
-- Rejouable autant de fois que voulu, backend arrêté :
--     psql -v ON_ERROR_STOP=1 -U postgres -d lms_db -f docs\demo_reset.sql
-- =====================================================================

BEGIN;

-- 1. Quiz (questions, réponses, historique des statuts du quiz)
TRUNCATE quiz CASCADE;

-- 2. Learning paths (sections, formations des sections, historique des statuts : en cascade)
DELETE FROM learning_path;

-- 3. Formations (modules, leçons, pièces jointes, public cible, compétences, formateurs affectés,
--    sessions et leurs formateurs, historiques des statuts : en cascade)
DELETE FROM training;

-- 4. Formateurs externes et anciens internes de test (sans Id Salesforce)
--    Les internes importés depuis Salesforce sont gardés.
DELETE FROM trainer WHERE salesforce_employee_id IS NULL;

-- 5. Entreprises (identifiants fiscaux, historique des statuts : en cascade)
DELETE FROM company;

-- 6. Historique du contenu : on garde seulement celui des formateurs internes restants
--    et celui des administrateurs (V11 : la création d'un admin est aussi tracée)
DELETE FROM admin_action_history
WHERE NOT (entity_name = 'TRAINER' AND entity_id IN (SELECT id FROM trainer))
  AND entity_name <> 'ADMIN';

-- 7. Les compteurs d'id repartent juste après le plus grand id restant
--    (les ids des données de démonstration restent stables d'un chargement à l'autre)
SELECT setval(pg_get_serial_sequence(t, 'id'), COALESCE(m, 0) + 1, false)
FROM (VALUES
    ('company',                         (SELECT MAX(id) FROM company)),
    ('company_tax_id',                  (SELECT MAX(id) FROM company_tax_id)),
    ('company_status_history',          (SELECT MAX(id) FROM company_status_history)),
    ('trainer',                         (SELECT MAX(id) FROM trainer)),
    ('trainer_status_history',          (SELECT MAX(id) FROM trainer_status_history)),
    ('training',                        (SELECT MAX(id) FROM training)),
    ('training_status_history',         (SELECT MAX(id) FROM training_status_history)),
    ('module',                          (SELECT MAX(id) FROM module)),
    ('lesson',                          (SELECT MAX(id) FROM lesson)),
    ('lesson_attachment',               (SELECT MAX(id) FROM lesson_attachment)),
    ('learning_path',                   (SELECT MAX(id) FROM learning_path)),
    ('learning_path_section',           (SELECT MAX(id) FROM learning_path_section)),
    ('learning_path_status_history',    (SELECT MAX(id) FROM learning_path_status_history)),
    ('training_session',                (SELECT MAX(id) FROM training_session)),
    ('training_session_status_history', (SELECT MAX(id) FROM training_session_status_history)),
    ('quiz',                            (SELECT MAX(id) FROM quiz)),
    ('question',                        (SELECT MAX(id) FROM question)),
    ('answer',                          (SELECT MAX(id) FROM answer)),
    ('quiz_status_history',             (SELECT MAX(id) FROM quiz_status_history)),
    ('admin_action_history',            (SELECT MAX(id) FROM admin_action_history)),
    ('admin_action_field_change',       (SELECT MAX(id) FROM admin_action_field_change))
) AS s(t, m);

COMMIT;

-- Vérification : il ne reste que les formateurs internes (Salesforce)
SELECT 'companies' AS element, COUNT(*) FROM company
UNION ALL SELECT 'trainers (internes Salesforce)', COUNT(*) FROM trainer
UNION ALL SELECT 'trainings', COUNT(*) FROM training
UNION ALL SELECT 'learning paths', COUNT(*) FROM learning_path
UNION ALL SELECT 'sessions', COUNT(*) FROM training_session;
