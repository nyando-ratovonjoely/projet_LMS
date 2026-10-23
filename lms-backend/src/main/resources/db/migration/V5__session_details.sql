-- ================================================================
-- V5 - Sessions : informations pratiques (mode, places, lien, lieu) + salles
-- ================================================================

-- Salles de formation, par pays
CREATE TABLE room (
    id          BIGSERIAL PRIMARY KEY,
    country_id  BIGINT NOT NULL REFERENCES country(id) ON DELETE RESTRICT,
    name        VARCHAR(150) NOT NULL,
    capacity    INT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_room_country_name UNIQUE (country_id, name),
    CONSTRAINT chk_room_capacity CHECK (capacity IS NULL OR capacity > 0)
);

CREATE INDEX idx_room_country ON room(country_id);

-- Informations pratiques d'une session
ALTER TABLE training_session
    ADD COLUMN delivery_mode_id SMALLINT REFERENCES delivery_mode(id) ON DELETE RESTRICT,
    ADD COLUMN max_participants INT,
    ADD COLUMN meeting_link     VARCHAR(500),
    ADD COLUMN country_id       BIGINT REFERENCES country(id) ON DELETE RESTRICT,
    ADD COLUMN room_id          BIGINT REFERENCES room(id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_session_max_participants CHECK (max_participants IS NULL OR max_participants > 0);

-- Sessions existantes (normalement aucune) : elles reprennent le mode de leur formation
UPDATE training_session ts
SET delivery_mode_id = t.delivery_mode_id
FROM training t
WHERE t.id = ts.training_id;

-- Le mode devient obligatoire
ALTER TABLE training_session ALTER COLUMN delivery_mode_id SET NOT NULL;

CREATE INDEX idx_training_session_room ON training_session(room_id);