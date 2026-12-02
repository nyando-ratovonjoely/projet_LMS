-- ================================================================
-- V10 : un même identifiant fiscal ne peut appartenir qu'à une seule entreprise
-- ================================================================
-- V1 empêche déjà une entreprise d'avoir deux identifiants du même type
-- (uq_company_tax_id : company_id + tax_id_type_id).
-- Ici : deux entreprises ne peuvent pas avoir le même identifiant (même type, même valeur).
-- La valeur est comparée sans espaces et sans tenir compte des majuscules ("fr 123" = "FR123"),
-- exactement comme la vérification de CompanyService. Les valeurs saisies ne sont pas modifiées.

CREATE UNIQUE INDEX uq_company_tax_id_type_value
    ON company_tax_id (tax_id_type_id, UPPER(REPLACE(value, ' ', '')));
