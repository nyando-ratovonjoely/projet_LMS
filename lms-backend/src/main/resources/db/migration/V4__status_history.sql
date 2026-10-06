-- ================================================================
-- V4 - Historique des statuts (cycle de vie) + corrections de conception
-- Le statut actuel n'est plus une colonne de l'élément :
-- c'est la DERNIÈRE ligne de sa table d'historique.
-- ================================================================

-- ---------- 1. Tables de statuts ----------

-- Actif / inactif : partagé par les entreprises et les formateurs
CREATE TABLE activation_status (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,
    label   VARCHAR(100) NOT NULL
);
INSERT INTO activation_status (code, label) VALUES
    ('ACTIVE', 'Active'),
    ('INACTIVE', 'Inactive');

-- Statuts d'un learning path (il n'en avait pas)
CREATE TABLE learning_path_status (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,
    label   VARCHAR(100) NOT NULL
);
INSERT INTO learning_path_status (code, label) VALUES
    ('DRAFT', 'Draft'),
    ('PUBLISHED', 'Published'),
    ('ARCHIVED', 'Archived');

-- Formation retirée (peut être republiée)
INSERT INTO training_status (code, label) VALUES ('ARCHIVED', 'Archived');

-- Quiz validé par l'admin après la génération par l'IA
INSERT INTO quiz_status (code, label) VALUES ('VALIDATED', 'Validated');

-- ---------- 2. Tables d'historique (une par élément) ----------

CREATE TABLE company_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    company_id            BIGINT NOT NULL REFERENCES company(id) ON DELETE CASCADE,
    activation_status_id  SMALLINT NOT NULL REFERENCES activation_status(id) ON DELETE RESTRICT,
    admin_id              BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);

CREATE TABLE trainer_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    trainer_id            BIGINT NOT NULL REFERENCES trainer(id) ON DELETE CASCADE,
    activation_status_id  SMALLINT NOT NULL REFERENCES activation_status(id) ON DELETE RESTRICT,
    admin_id              BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);

CREATE TABLE training_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    training_id           BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    training_status_id    SMALLINT NOT NULL REFERENCES training_status(id) ON DELETE RESTRICT,
    admin_id              BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);

CREATE TABLE learning_path_status_history (
    id                       BIGSERIAL PRIMARY KEY,
    learning_path_id         BIGINT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    learning_path_status_id  SMALLINT NOT NULL REFERENCES learning_path_status(id) ON DELETE RESTRICT,
    admin_id                 BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment                  VARCHAR(255)
);

CREATE TABLE training_session_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    training_session_id   BIGINT NOT NULL REFERENCES training_session(id) ON DELETE CASCADE,
    session_status_id     SMALLINT NOT NULL REFERENCES session_status(id) ON DELETE RESTRICT,
    admin_id              BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);

CREATE TABLE quiz_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    quiz_id               BIGINT NOT NULL REFERENCES quiz(id) ON DELETE CASCADE,
    quiz_status_id        SMALLINT NOT NULL REFERENCES quiz_status(id) ON DELETE RESTRICT,
    admin_id              BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);

CREATE INDEX idx_company_status_history       ON company_status_history(company_id, changed_at);
CREATE INDEX idx_trainer_status_history       ON trainer_status_history(trainer_id, changed_at);
CREATE INDEX idx_training_status_history      ON training_status_history(training_id, changed_at);
CREATE INDEX idx_learning_path_status_history ON learning_path_status_history(learning_path_id, changed_at);
CREATE INDEX idx_session_status_history       ON training_session_status_history(training_session_id, changed_at);
CREATE INDEX idx_quiz_status_history          ON quiz_status_history(quiz_id, changed_at);

-- ---------- 3. Reprise des statuts existants ----------

-- Entreprises : ACTIVE à la création, puis INACTIVE si elle est désactivée aujourd'hui
INSERT INTO company_status_history (company_id, activation_status_id, changed_at)
SELECT id, (SELECT id FROM activation_status WHERE code = 'ACTIVE'), created_at
FROM company;

INSERT INTO company_status_history (company_id, activation_status_id, changed_at)
SELECT id, (SELECT id FROM activation_status WHERE code = 'INACTIVE'), updated_at
FROM company WHERE is_active = FALSE;

-- Formateurs : même principe
INSERT INTO trainer_status_history (trainer_id, activation_status_id, changed_at)
SELECT id, (SELECT id FROM activation_status WHERE code = 'ACTIVE'), created_at
FROM trainer;

INSERT INTO trainer_status_history (trainer_id, activation_status_id, changed_at)
SELECT id, (SELECT id FROM activation_status WHERE code = 'INACTIVE'), updated_at
FROM trainer WHERE is_active = FALSE;

-- Formations : DRAFT à la création, puis le statut actuel s'il est différent
INSERT INTO training_status_history (training_id, training_status_id, changed_at)
SELECT id, (SELECT id FROM training_status WHERE code = 'DRAFT'), created_at
FROM training;

INSERT INTO training_status_history (training_id, training_status_id, changed_at)
SELECT t.id, t.training_status_id, t.updated_at
FROM training t
JOIN training_status s ON s.id = t.training_status_id
WHERE s.code <> 'DRAFT';

-- Learning paths existants : DRAFT
INSERT INTO learning_path_status_history (learning_path_id, learning_path_status_id, changed_at)
SELECT id, (SELECT id FROM learning_path_status WHERE code = 'DRAFT'), created_at
FROM learning_path;

-- Sessions et quiz existants : leur statut actuel
INSERT INTO training_session_status_history (training_session_id, session_status_id, changed_at)
SELECT id, session_status_id, created_at FROM training_session;

INSERT INTO quiz_status_history (quiz_id, quiz_status_id, changed_at)
SELECT id, quiz_status_id, created_at FROM quiz;

-- ---------- 4. Vues qui utilisent les anciennes colonnes ----------
-- Supprimées ici, recréées automatiquement par leurs fichiers R__ (étape 2)
DROP VIEW IF EXISTS v_company_list;
DROP VIEW IF EXISTS v_trainer_list;
DROP VIEW IF EXISTS v_training_list;

-- ---------- 5. Suppression des anciennes colonnes de statut ----------
ALTER TABLE company          DROP COLUMN is_active;
ALTER TABLE trainer          DROP COLUMN is_active;
ALTER TABLE training         DROP COLUMN training_status_id;
ALTER TABLE training_session DROP COLUMN session_status_id;
ALTER TABLE quiz             DROP COLUMN quiz_status_id;

-- ---------- 6. Vues du statut actuel (dernière ligne de chaque historique) ----------

CREATE VIEW v_company_current_status AS
SELECT DISTINCT ON (h.company_id)
       h.company_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM company_status_history h
JOIN activation_status s ON s.id = h.activation_status_id
ORDER BY h.company_id, h.changed_at DESC, h.id DESC;

CREATE VIEW v_trainer_current_status AS
SELECT DISTINCT ON (h.trainer_id)
       h.trainer_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM trainer_status_history h
JOIN activation_status s ON s.id = h.activation_status_id
ORDER BY h.trainer_id, h.changed_at DESC, h.id DESC;

CREATE VIEW v_training_current_status AS
SELECT DISTINCT ON (h.training_id)
       h.training_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM training_status_history h
JOIN training_status s ON s.id = h.training_status_id
ORDER BY h.training_id, h.changed_at DESC, h.id DESC;

CREATE VIEW v_learning_path_current_status AS
SELECT DISTINCT ON (h.learning_path_id)
       h.learning_path_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM learning_path_status_history h
JOIN learning_path_status s ON s.id = h.learning_path_status_id
ORDER BY h.learning_path_id, h.changed_at DESC, h.id DESC;

CREATE VIEW v_session_current_status AS
SELECT DISTINCT ON (h.training_session_id)
       h.training_session_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM training_session_status_history h
JOIN session_status s ON s.id = h.session_status_id
ORDER BY h.training_session_id, h.changed_at DESC, h.id DESC;

CREATE VIEW v_quiz_current_status AS
SELECT DISTINCT ON (h.quiz_id)
       h.quiz_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM quiz_status_history h
JOIN quiz_status s ON s.id = h.quiz_status_id
ORDER BY h.quiz_id, h.changed_at DESC, h.id DESC;

-- ---------- 7. Corrections de conception ----------

-- PUBLISH n'est plus un type d'action du contenu : les publications vont dans
-- training_status_history. On le supprime s'il n'a jamais été utilisé.
DELETE FROM action_type
WHERE code = 'PUBLISH'
  AND NOT EXISTS (SELECT 1 FROM admin_action_history h WHERE h.action_type_id = action_type.id);

-- Nom cohérent avec competency_id et competency_level
ALTER TABLE competence RENAME TO competency;
ALTER SEQUENCE competence_id_seq RENAME TO competency_id_seq;
ALTER TABLE competency RENAME CONSTRAINT competence_pkey TO competency_pkey;
ALTER TABLE competency RENAME CONSTRAINT competence_name_key TO competency_name_key;