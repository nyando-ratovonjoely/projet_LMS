-- Vue qui rassemble toutes les tables de référence en une seule.
-- ref_type = nom de la liste, row_key = identifiant unique de la ligne
CREATE OR REPLACE VIEW v_reference_data AS
SELECT
    t.ref_type || '-' || t.ref_id AS row_key,
    t.ref_type,
    t.ref_id,
    t.code,
    t.label
FROM (
    SELECT 'trainerTypes'         AS ref_type, id AS ref_id, code, label FROM trainer_type
    UNION ALL
    SELECT 'trainingCategories',   id, code, label FROM training_category
    UNION ALL
    SELECT 'deliveryModes',        id, code, label FROM delivery_mode
    UNION ALL
    SELECT 'trainingLevels',       id, code, label FROM training_level
    UNION ALL
    SELECT 'trainingStatuses',     id, code, label FROM training_status
    UNION ALL
    SELECT 'targetRoles',          id, code, label FROM target_role
    UNION ALL
    SELECT 'competencyLevels',     id, code, label FROM competency_level
    UNION ALL
    SELECT 'lessonTypes',          id, code, label FROM lesson_type
    UNION ALL
    SELECT 'attachmentTypes',      id, code, label FROM attachment_type
    UNION ALL
    SELECT 'sessionStatuses',      id, code, label FROM session_status
    UNION ALL
    SELECT 'quizStatuses',         id, code, label FROM quiz_status
    UNION ALL
    SELECT 'actionTypes',          id, code, label FROM action_type
    UNION ALL
    SELECT 'activationStatuses',   id, code, label FROM activation_status
    UNION ALL
    SELECT 'learningPathStatuses', id, code, label FROM learning_path_status
    UNION ALL
    SELECT 'adminRoles',           id, code, label FROM admin_role
) t;