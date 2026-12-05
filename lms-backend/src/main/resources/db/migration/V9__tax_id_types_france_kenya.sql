-- ================================================================
-- V9 : identifiants fiscaux de la France et du Kenya
-- ================================================================
-- Comme pour Madagascar (NIF, STAT) et Maurice (BRN, TAN), chaque pays a ses
-- identifiants d'entreprise. Le formulaire d'une entreprise les affiche selon
-- le pays choisi, et le service vérifie qu'ils appartiennent bien à ce pays.
-- Seulement des ajouts : aucune donnée existante n'est modifiée.

INSERT INTO tax_id_type (country_id, code, label)
    -- France : numéro d'entreprise (9 chiffres) et numéro de TVA intracommunautaire (FR + 11 caractères)
    SELECT id, 'SIREN', 'Système d''Identification du Répertoire des Entreprises' FROM country WHERE abbreviation = 'FR'
    UNION ALL
    SELECT id, 'TVA', 'Numéro de TVA intracommunautaire' FROM country WHERE abbreviation = 'FR'
    UNION ALL
    -- Kenya : numéro fiscal de la Kenya Revenue Authority et numéro d'immatriculation de la société
    SELECT id, 'KRA_PIN', 'KRA Personal Identification Number' FROM country WHERE abbreviation = 'KE'
    UNION ALL
    SELECT id, 'CRN', 'Company Registration Number' FROM country WHERE abbreviation = 'KE';
