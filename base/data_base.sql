-- ================================================================
-- SEED DATA - Reference tables (must-have to avoid empty dropdowns)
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