-- ================================================================
-- V8 : un employé Salesforce ne peut être formateur qu'une seule fois
-- ================================================================
-- Le service vérifie déjà la règle (« This employee is already registered as a trainer »),
-- mais deux créations envoyées en même temps pourraient passer toutes les deux.
-- L'index unique rend le doublon impossible au niveau de la base.
-- Les formateurs externes ont salesforce_employee_id = NULL : PostgreSQL accepte
-- plusieurs NULL dans un index unique, ils ne sont donc pas concernés.
CREATE UNIQUE INDEX uq_trainer_salesforce_employee_id ON trainer(salesforce_employee_id);
