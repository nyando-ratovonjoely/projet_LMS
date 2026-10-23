-- ================================================================
-- V6 - Salles de formation (données)
-- Toute modification ultérieure = nouveau fichier (V7, V8...)
-- ================================================================

INSERT INTO room (country_id, name, capacity)
SELECT id, 'Ebene Training Room', 20 FROM country WHERE abbreviation = 'MU'
UNION ALL
SELECT id, 'Port Louis Conference Room', 30 FROM country WHERE abbreviation = 'MU'
UNION ALL
SELECT id, 'Antananarivo Training Room', 25 FROM country WHERE abbreviation = 'MG'
UNION ALL
SELECT id, 'Antananarivo Meeting Room', 10 FROM country WHERE abbreviation = 'MG';