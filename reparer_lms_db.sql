-- =====================================================================
-- RÉPARATION DE lms_db (à lancer UNE fois, backend arrêté)
-- =====================================================================
-- La migration V12 de la branche "isolation" a été appliquée par erreur à lms_db
-- (pendant les tests). Ce script remet lms_db comme la branche principale l'attend :
--   1. la colonne trainer.salesforce_employee_id et son index unique (V8) ;
--   2. les identifiants Salesforce des formateurs internes (relus dans backup_avant_demo.sql,
--      sauvegarde du 5 décembre ; chaque ligne vérifie aussi l'email, par sécurité) ;
--   3. suppression du formateur de test "Test Isolation" créé pendant la vérification ;
--   4. V12 retirée de l'historique de Flyway.
-- La vue v_trainer_list est supprimée : Flyway la recrée (avec la colonne) au prochain
-- démarrage de la branche principale.
--
--     psql -v ON_ERROR_STOP=1 -U postgres -d lms_db -f reparer_lms_db.sql
--
-- Ce fichier peut être supprimé ensuite (ne pas le mettre dans Git).
-- =====================================================================

BEGIN;

-- 1. La colonne et son index
DROP VIEW IF EXISTS v_trainer_list;
ALTER TABLE trainer ADD COLUMN salesforce_employee_id VARCHAR(100);
CREATE UNIQUE INDEX uq_trainer_salesforce_employee_id ON trainer(salesforce_employee_id);

-- 2. Les identifiants Salesforce des formateurs internes
UPDATE trainer SET salesforce_employee_id = 'EMP-001'            WHERE id = 1 AND email = 'aina.rakoto@spoon.mu';
UPDATE trainer SET salesforce_employee_id = '005WU00001Aa74kYAB' WHERE id = 6 AND email = 'kevin.lebon@spoon-lms.com';
UPDATE trainer SET salesforce_employee_id = '005WU00001AjYNRYA3' WHERE id = 7 AND email = 'jean.claude@spoon-lms.com';

-- 3. Le formateur de test (son historique de statuts part en cascade)
DELETE FROM admin_action_history
 WHERE entity_name = 'TRAINER'
   AND entity_id IN (SELECT id FROM trainer WHERE email = 'test.isolation@example.com');
DELETE FROM trainer WHERE email = 'test.isolation@example.com';

-- 4. Flyway : V12 n'a jamais existé pour la branche principale
DELETE FROM flyway_schema_history WHERE version = '12';

COMMIT;

-- Vérification : chaque formateur interne doit avoir son identifiant Salesforce
-- (un interne créé après le 5 décembre aurait une valeur vide : me le signaler)
SELECT t.id, t.first_name, t.last_name, t.email, t.salesforce_employee_id
FROM trainer t
JOIN trainer_type tt ON tt.id = t.trainer_type_id
WHERE tt.code = 'INTERNAL'
ORDER BY t.id;
