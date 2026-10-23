-- ================================================================
-- V7 : connexion de l'administrateur avec son compte Salesforce
-- ================================================================
-- L'admin se connecte désormais avec Salesforce (OAuth 2.0 / OpenID Connect) :
-- c'est Salesforce qui vérifie le mot de passe, le LMS n'en stocke plus aucun.
-- La colonne est gardée (aucune donnée supprimée) mais devient facultative.
ALTER TABLE admin ALTER COLUMN password DROP NOT NULL;
