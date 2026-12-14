-- ================================================================
-- V12 : version isolée, sans Salesforce (base lms_db_isolation)
-- ================================================================
-- Les formateurs internes ne sont plus importés depuis Salesforce :
-- la colonne salesforce_employee_id (et son index unique, V8) n'a plus de raison d'être.
-- La vue v_trainer_list utilise cette colonne : on la supprime d'abord,
-- puis Flyway la recrée sans la colonne (fichier R__v_trainer_list.sql, modifié).
DROP VIEW IF EXISTS v_trainer_list;

-- Supprime aussi l'index uq_trainer_salesforce_employee_id
ALTER TABLE trainer DROP COLUMN salesforce_employee_id;
