-- ================================================================
-- V11 : gestion des administrateurs (rôle + historique des statuts)
-- ================================================================

-- 1. Rôle d'un admin : table de référence (une seule valeur pour l'instant).
--    Le rôle n'est utilisé par aucune règle : il prépare les évolutions.
CREATE TABLE admin_role (
    id      SMALLSERIAL PRIMARY KEY,
    code    VARCHAR(20) NOT NULL UNIQUE,
    label   VARCHAR(100) NOT NULL
);
INSERT INTO admin_role (code, label) VALUES
    ('ADMIN', 'Administrator');

-- 2. Chaque admin a un rôle : les admins existants reçoivent ADMIN
ALTER TABLE admin ADD COLUMN role_id SMALLINT;
UPDATE admin SET role_id = (SELECT id FROM admin_role WHERE code = 'ADMIN');
ALTER TABLE admin ALTER COLUMN role_id SET NOT NULL;
ALTER TABLE admin ADD CONSTRAINT fk_admin_role
    FOREIGN KEY (role_id) REFERENCES admin_role(id) ON DELETE RESTRICT;

-- 3. Historique des statuts d'un admin (ACTIVE / INACTIVE), sur le modèle de trainer_status_history.
--    admin_id = l'admin CONCERNÉ ; changed_by_admin_id = l'admin qui a fait le changement
--    (null quand c'est le système, ex : admin initial créé au démarrage).
CREATE TABLE admin_status_history (
    id                    BIGSERIAL PRIMARY KEY,
    admin_id              BIGINT NOT NULL REFERENCES admin(id) ON DELETE CASCADE,
    activation_status_id  SMALLINT NOT NULL REFERENCES activation_status(id) ON DELETE RESTRICT,
    changed_by_admin_id   BIGINT REFERENCES admin(id) ON DELETE SET NULL,
    changed_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    comment               VARCHAR(255)
);
CREATE INDEX idx_admin_status_history_admin ON admin_status_history(admin_id, changed_at);

-- 4. Les admins existants sont ACTIVE depuis leur création
INSERT INTO admin_status_history (admin_id, activation_status_id, changed_at)
SELECT id, (SELECT id FROM activation_status WHERE code = 'ACTIVE'), created_at
FROM admin;

-- 5. Statut actuel d'un admin = dernière ligne de son historique (même modèle que V4)
CREATE VIEW v_admin_current_status AS
SELECT DISTINCT ON (h.admin_id)
       h.admin_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM admin_status_history h
JOIN activation_status s ON s.id = h.activation_status_id
ORDER BY h.admin_id, h.changed_at DESC, h.id DESC;
