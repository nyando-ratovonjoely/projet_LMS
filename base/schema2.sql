-- ================================================================
-- LMS ADMIN BACK-OFFICE - COMPLETE POSTGRESQL SCHEMA (v2)
-- Spoon Consulting - Mémoire de fin d'études
-- Changelog v2: learning_path avec sous-sections ordonnées
--               (learning_path_section + learning_path_section_training)
--               outline -> varchar(131072), outcomes -> varchar(255)
-- ================================================================

-- ================================================================
-- 1. ADMIN
-- ================================================================
CREATE TABLE admin (
    id              BIGSERIAL PRIMARY KEY,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- ================================================================
-- 2. COUNTRY
-- ================================================================
CREATE TABLE country (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    abbreviation    VARCHAR(5) NOT NULL UNIQUE,
    phone_code      VARCHAR(5) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- ================================================================
-- 3. COMPANY (+ tax identifiers, generalized per country)
-- ================================================================
CREATE TABLE tax_id_type (
    id              BIGSERIAL PRIMARY KEY,
    country_id      BIGINT NOT NULL REFERENCES country(id) ON DELETE RESTRICT,
    code            VARCHAR(20) NOT NULL,      -- ex: NIF, STAT, BRN, TAN
    label           VARCHAR(100) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_tax_id_type_country_code UNIQUE (country_id, code)
);

CREATE TABLE company (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    phone           VARCHAR(30),
    address         VARCHAR(255),
    country_id      BIGINT NOT NULL REFERENCES country(id) ON DELETE RESTRICT,
    brief           TEXT,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE company_tax_id (
    id              BIGSERIAL PRIMARY KEY,
    company_id      BIGINT NOT NULL REFERENCES company(id) ON DELETE CASCADE,
    tax_id_type_id  BIGINT NOT NULL REFERENCES tax_id_type(id) ON DELETE RESTRICT,
    value           VARCHAR(50) NOT NULL,
    CONSTRAINT uq_company_tax_id UNIQUE (company_id, tax_id_type_id)
);

-- ================================================================
-- 4. TRAINER
-- ================================================================
CREATE TABLE trainer_type (
    id              SMALLSERIAL PRIMARY KEY,
    code            VARCHAR(20) NOT NULL UNIQUE,   -- INTERNAL, EXTERNAL
    label           VARCHAR(100) NOT NULL
);

CREATE TABLE trainer (
    id                      BIGSERIAL PRIMARY KEY,
    trainer_type_id         SMALLINT NOT NULL REFERENCES trainer_type(id) ON DELETE RESTRICT,
    first_name              VARCHAR(100) NOT NULL,
    last_name               VARCHAR(100) NOT NULL,
    email                   VARCHAR(150) NOT NULL UNIQUE,
    phone                   VARCHAR(30),
    country_id              BIGINT NOT NULL REFERENCES country(id) ON DELETE RESTRICT,
    specialty               VARCHAR(200) NOT NULL,
    company_id              BIGINT REFERENCES company(id) ON DELETE RESTRICT,       -- NOT NULL only if EXTERNAL (app-level check)
    salesforce_employee_id  VARCHAR(100),                                            -- filled only if INTERNAL
    is_active               BOOLEAN NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMP NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP NOT NULL DEFAULT now()
);

-- ================================================================
-- 5. TRAINING (+ reference tables)
-- ================================================================
CREATE TABLE training_category (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(50) NOT NULL UNIQUE,   -- SALES, TECHNICAL, LEADERSHIP, PROJECT_MANAGEMENT, AI_DATA, COMPLIANCE
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE delivery_mode (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- FACE_TO_FACE, VIRTUAL, HYBRID, ELEARNING
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE training_level (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- BEGINNER, INTERMEDIATE, ADVANCED, EXPERT
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE training_status (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- DRAFT, PUBLISHED
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE target_role (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(50) NOT NULL UNIQUE,   -- F0, F_MINUS_1, G0...G11, PROMOTED, ALL
    label   VARCHAR(150) NOT NULL
);

CREATE TABLE competency_level (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- BASIC, INTERMEDIATE, ADVANCED, EXPERT
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE competence (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE training (
    id                  BIGSERIAL PRIMARY KEY,
    title               VARCHAR(200) NOT NULL,
    description         TEXT,
    category_id         SMALLINT NOT NULL REFERENCES training_category(id) ON DELETE RESTRICT,
    number_of_days      NUMERIC(4,1) NOT NULL,
    delivery_mode_id    SMALLINT NOT NULL REFERENCES delivery_mode(id) ON DELETE RESTRICT,
    level_id            SMALLINT NOT NULL REFERENCES training_level(id) ON DELETE RESTRICT,
    provider_type_id    SMALLINT NOT NULL REFERENCES trainer_type(id) ON DELETE RESTRICT,
    max_participants    INT,
    outline             VARCHAR(131072),      -- Training Outline - texte riche (HTML)
    outcomes            VARCHAR(255),         -- Training Outcomes - texte court
    training_status_id  SMALLINT NOT NULL REFERENCES training_status(id) ON DELETE RESTRICT,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE training_target_role (
    training_id     BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    target_role_id  SMALLINT NOT NULL REFERENCES target_role(id) ON DELETE RESTRICT,
    PRIMARY KEY (training_id, target_role_id)
);

CREATE TABLE training_competency (
    training_id         BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    competency_id       BIGINT NOT NULL REFERENCES competence(id) ON DELETE RESTRICT,
    competency_level_id SMALLINT NOT NULL REFERENCES competency_level(id) ON DELETE RESTRICT,
    PRIMARY KEY (training_id, competency_id)
);

-- Trainer <-> Training assignment (axis 1)
CREATE TABLE training_trainer (
    training_id     BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    trainer_id      BIGINT NOT NULL REFERENCES trainer(id) ON DELETE CASCADE,
    PRIMARY KEY (training_id, trainer_id)
);

-- ================================================================
-- 6. MODULE / LESSON
-- ================================================================
CREATE TABLE lesson_type (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- THEORY, PRACTICE, CASE_STUDY, EXERCISE, VIDEO
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE attachment_type (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(10) NOT NULL UNIQUE,   -- FILE, LINK
    label   VARCHAR(50) NOT NULL
);

CREATE TABLE module (
    id              BIGSERIAL PRIMARY KEY,
    training_id     BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    position        INT NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_module_position UNIQUE (training_id, position)
);

CREATE TABLE lesson (
    id                  BIGSERIAL PRIMARY KEY,
    module_id           BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    title               VARCHAR(200) NOT NULL,
    position            INT NOT NULL,
    lesson_type_id      SMALLINT NOT NULL REFERENCES lesson_type(id) ON DELETE RESTRICT,
    duration_minutes    INT NOT NULL,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_lesson_position UNIQUE (module_id, position)
);

CREATE TABLE lesson_attachment (
    id                  BIGSERIAL PRIMARY KEY,
    lesson_id           BIGINT NOT NULL REFERENCES lesson(id) ON DELETE CASCADE,
    attachment_type_id  SMALLINT NOT NULL REFERENCES attachment_type(id) ON DELETE RESTRICT,
    file_url            VARCHAR(500),       -- filled if attachment_type = FILE
    file_extension      VARCHAR(10),        -- PDF, PPTX, DOCX, XLSX...
    external_link       VARCHAR(500),       -- filled if attachment_type = LINK
    name                VARCHAR(255) NOT NULL,
    position            INT NOT NULL,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_lesson_attachment_position UNIQUE (lesson_id, position)
);

-- ================================================================
-- 7. LEARNING PATH (avec sous-sections, comme module/lesson)
-- ================================================================
CREATE TABLE learning_path (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- Sous-section d'un learning path (équivalent d'un "module" pour un parcours)
CREATE TABLE learning_path_section (
    id                  BIGSERIAL PRIMARY KEY,
    learning_path_id    BIGINT NOT NULL REFERENCES learning_path(id) ON DELETE CASCADE,
    title               VARCHAR(200) NOT NULL,
    position            INT NOT NULL,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_learning_path_section_position UNIQUE (learning_path_id, position)
);

-- Formations rattachées à une section, de façon ordonnée
CREATE TABLE learning_path_section_training (
    learning_path_section_id   BIGINT NOT NULL REFERENCES learning_path_section(id) ON DELETE CASCADE,
    training_id                 BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    position                    INT NOT NULL,
    PRIMARY KEY (learning_path_section_id, training_id),
    CONSTRAINT uq_lp_section_training_position UNIQUE (learning_path_section_id, position)
);

-- ================================================================
-- 8. TRAINING SESSION
-- ================================================================
CREATE TABLE session_status (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- PLANNED, IN_PROGRESS, COMPLETED, CANCELLED
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE training_session (
    id                  BIGSERIAL PRIMARY KEY,
    training_id         BIGINT NOT NULL REFERENCES training(id) ON DELETE CASCADE,
    start_date          DATE NOT NULL,
    end_date            DATE NOT NULL,
    session_status_id   SMALLINT NOT NULL REFERENCES session_status(id) ON DELETE RESTRICT,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT chk_session_dates CHECK (end_date >= start_date)
);

-- Trainer <-> Session assignment (axis 2)
CREATE TABLE session_trainer (
    training_session_id    BIGINT NOT NULL REFERENCES training_session(id) ON DELETE CASCADE,
    trainer_id              BIGINT NOT NULL REFERENCES trainer(id) ON DELETE CASCADE,
    PRIMARY KEY (training_session_id, trainer_id)
);

-- ================================================================
-- 9. QUIZ
-- ================================================================
CREATE TABLE quiz_status (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- NOT_GENERATED, GENERATED
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE quiz (
    id                  BIGSERIAL PRIMARY KEY,
    training_id         BIGINT NOT NULL UNIQUE REFERENCES training(id) ON DELETE CASCADE,
    quiz_status_id      SMALLINT NOT NULL REFERENCES quiz_status(id) ON DELETE RESTRICT,
    number_of_questions INT,
    duration_minutes    INT,
    generated_at        TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE question (
    id          BIGSERIAL PRIMARY KEY,
    quiz_id     BIGINT NOT NULL REFERENCES quiz(id) ON DELETE CASCADE,
    statement   TEXT NOT NULL,
    position    INT NOT NULL,
    CONSTRAINT uq_question_position UNIQUE (quiz_id, position)
);

CREATE TABLE answer (
    id              BIGSERIAL PRIMARY KEY,
    question_id     BIGINT NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    text            VARCHAR(500) NOT NULL,
    is_correct      BOOLEAN NOT NULL DEFAULT FALSE,
    position        INT NOT NULL,
    CONSTRAINT uq_answer_position UNIQUE (question_id, position)
);

-- ================================================================
-- 10. ADMIN ACTION HISTORY (full audit trail, field-level)
-- ================================================================
CREATE TABLE action_type (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,   -- CREATE, UPDATE, DELETE, PUBLISH
    label   VARCHAR(100) NOT NULL
);

CREATE TABLE admin_action_history (
    id              BIGSERIAL PRIMARY KEY,
    admin_id        BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    action_type_id  SMALLINT NOT NULL REFERENCES action_type(id) ON DELETE RESTRICT,
    entity_name     VARCHAR(50) NOT NULL,      -- ex: TRAINING, TRAINER, COMPANY, TRAINING_SESSION, LEARNING_PATH
    entity_id       BIGINT NOT NULL,
    action_date     TIMESTAMP NOT NULL DEFAULT now()
);

-- Field-level change log: lets you reconstruct any field's value at any point in time
CREATE TABLE admin_action_field_change (
    id                          BIGSERIAL PRIMARY KEY,
    admin_action_history_id     BIGINT NOT NULL REFERENCES admin_action_history(id) ON DELETE CASCADE,
    field_name                  VARCHAR(100) NOT NULL,
    old_value                   TEXT,
    new_value                   TEXT
);

-- ================================================================
-- INDEXES
-- ================================================================
CREATE INDEX idx_company_country ON company(country_id);
CREATE INDEX idx_tax_id_type_country ON tax_id_type(country_id);
CREATE INDEX idx_company_tax_id_company ON company_tax_id(company_id);

CREATE INDEX idx_trainer_type ON trainer(trainer_type_id);
CREATE INDEX idx_trainer_country ON trainer(country_id);
CREATE INDEX idx_trainer_company ON trainer(company_id);

CREATE INDEX idx_training_category ON training(category_id);
CREATE INDEX idx_training_status ON training(training_status_id);
CREATE INDEX idx_training_target_role_role ON training_target_role(target_role_id);
CREATE INDEX idx_training_competency_competency ON training_competency(competency_id);
CREATE INDEX idx_training_trainer_trainer ON training_trainer(trainer_id);

CREATE INDEX idx_module_training ON module(training_id);
CREATE INDEX idx_lesson_module ON lesson(module_id);
CREATE INDEX idx_lesson_attachment_lesson ON lesson_attachment(lesson_id);

CREATE INDEX idx_learning_path_section_path ON learning_path_section(learning_path_id);
CREATE INDEX idx_lp_section_training_training ON learning_path_section_training(training_id);

CREATE INDEX idx_training_session_training ON training_session(training_id);
CREATE INDEX idx_session_trainer_trainer ON session_trainer(trainer_id);

CREATE INDEX idx_question_quiz ON question(quiz_id);
CREATE INDEX idx_answer_question ON answer(question_id);

CREATE INDEX idx_admin_action_history_admin ON admin_action_history(admin_id);
CREATE INDEX idx_admin_action_history_entity ON admin_action_history(entity_name, entity_id);
CREATE INDEX idx_admin_action_history_date ON admin_action_history(action_date);
CREATE INDEX idx_admin_action_field_change_history ON admin_action_field_change(admin_action_history_id);
CREATE INDEX idx_admin_action_field_change_field ON admin_action_field_change(field_name);

-- ================================================================
-- SEED DATA - Reference tables
-- ================================================================
INSERT INTO trainer_type (code, label) VALUES
    ('INTERNAL', 'Internal Staff'),
    ('EXTERNAL', 'External Vendor');

INSERT INTO training_category (code, label) VALUES
    ('SALES', 'Sales'),
    ('TECHNICAL', 'Technical'),
    ('LEADERSHIP', 'Leadership'),
    ('PROJECT_MANAGEMENT', 'Project Management'),
    ('AI_DATA', 'AI & Data'),
    ('COMPLIANCE', 'Compliance');

INSERT INTO delivery_mode (code, label) VALUES
    ('FACE_TO_FACE', 'Face-to-Face'),
    ('VIRTUAL', 'Virtual'),
    ('HYBRID', 'Hybrid'),
    ('ELEARNING', 'E-Learning');

INSERT INTO training_level (code, label) VALUES
    ('BEGINNER', 'Beginner'),
    ('INTERMEDIATE', 'Intermediate'),
    ('ADVANCED', 'Advanced'),
    ('EXPERT', 'Expert');

INSERT INTO training_status (code, label) VALUES
    ('DRAFT', 'Draft'),
    ('PUBLISHED', 'Published');

INSERT INTO competency_level (code, label) VALUES
    ('BASIC', 'Basic'),
    ('INTERMEDIATE', 'Intermediate'),
    ('ADVANCED', 'Advanced'),
    ('EXPERT', 'Expert');

INSERT INTO lesson_type (code, label) VALUES
    ('THEORY', 'Theory'),
    ('PRACTICE', 'Practice'),
    ('CASE_STUDY', 'Case Study'),
    ('EXERCISE', 'Exercise'),
    ('VIDEO', 'Video');

INSERT INTO attachment_type (code, label) VALUES
    ('FILE', 'File'),
    ('LINK', 'Link');

INSERT INTO session_status (code, label) VALUES
    ('PLANNED', 'Planned'),
    ('IN_PROGRESS', 'In Progress'),
    ('COMPLETED', 'Completed'),
    ('CANCELLED', 'Cancelled');

INSERT INTO quiz_status (code, label) VALUES
    ('NOT_GENERATED', 'Not Generated'),
    ('GENERATED', 'Generated');

INSERT INTO action_type (code, label) VALUES
    ('CREATE', 'Create'),
    ('UPDATE', 'Update'),
    ('DELETE', 'Delete'),
    ('PUBLISH', 'Publish');

INSERT INTO country (name, abbreviation, phone_code) VALUES
    ('Mauritius', 'MU', '+230'),
    ('Madagascar', 'MG', '+261'),
    ('France', 'FR', '+33'),
    ('Kenya', 'KE', '+254'),
    ('South Africa', 'ZA', '+27'),
    ('Réunion', 'RE', '+262'),
    ('India', 'IN', '+91'),
    ('United Arab Emirates', 'AE', '+971');

INSERT INTO tax_id_type (country_id, code, label)
    SELECT id, 'NIF', 'Numéro d''Identification Fiscale' FROM country WHERE abbreviation = 'MG'
    UNION ALL
    SELECT id, 'STAT', 'Numéro Statistique' FROM country WHERE abbreviation = 'MG'
    UNION ALL
    SELECT id, 'BRN', 'Business Registration Number' FROM country WHERE abbreviation = 'MU'
    UNION ALL
    SELECT id, 'TAN', 'Tax Account Number' FROM country WHERE abbreviation = 'MU';

INSERT INTO target_role (code, label) VALUES
    ('F0', 'F0_Consultant Newbies'),
    ('F_MINUS_1', 'F-1_Consultant Newbies'),
    ('G0', 'G0_Consultant 1st yr Newbies'),
    ('G1', 'G1_Consultant 2nd yr'),
    ('G2', 'G2_Consultant 3rd yr'),
    ('G3', 'G3_Confirmed 1st yr & 2nd year'),
    ('G4', 'G4_Confirmed 3rd yr'),
    ('G5', 'G5_Senior'),
    ('G6', 'G6_Senior'),
    ('G7', 'G7_Senior'),
    ('G8', 'G8_Associate Manager'),
    ('G9', 'G9_Managing'),
    ('G10', 'G10_Partner'),
    ('G11', 'G11_Pole Service'),
    ('PROMOTED', 'Promoted'),
    ('ALL', 'All');