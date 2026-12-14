-- V17 : messages texte entre le client et l'artisan d'une mission, signalement et moderation.

CREATE TABLE message_mission (
    id BIGSERIAL PRIMARY KEY,
    mission_id BIGINT NOT NULL,
    auteur_id BIGINT NOT NULL,
    contenu VARCHAR(1000) NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    signale_le TIMESTAMPTZ,
    classe_le TIMESTAMPTZ,
    masque_le TIMESTAMPTZ,
    CONSTRAINT fk_message_mission FOREIGN KEY (mission_id) REFERENCES mission (id),
    CONSTRAINT fk_message_auteur FOREIGN KEY (auteur_id) REFERENCES utilisateur (id),
    CONSTRAINT ck_message_contenu CHECK (length(contenu) > 0)
);

-- Conversation d'une mission, les plus recents d'abord.
CREATE INDEX idx_message_mission ON message_mission (mission_id, cree_le DESC, id DESC);
-- File de moderation : signales, ni classes ni masques.
CREATE INDEX idx_message_signale ON message_mission (signale_le)
    WHERE signale_le IS NOT NULL AND classe_le IS NULL AND masque_le IS NULL;
CREATE INDEX idx_message_auteur ON message_mission (auteur_id);
