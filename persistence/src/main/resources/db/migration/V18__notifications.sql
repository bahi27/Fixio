-- V18 : notifications dans l'interface (type et cible seulement, aucun texte) et choix des emails.

CREATE TABLE notification (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    cible_id BIGINT NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    lue_le TIMESTAMPTZ,
    CONSTRAINT fk_notification_utilisateur FOREIGN KEY (utilisateur_id)
        REFERENCES utilisateur (id) ON DELETE CASCADE,
    CONSTRAINT ck_notification_type CHECK (type IN ('NOUVELLE_OFFRE', 'OFFRE_ACCEPTEE',
        'NOUVEAU_MESSAGE', 'MISSION_PLANIFIEE', 'MISSION_DEMARREE', 'MISSION_TERMINEE',
        'MISSION_ANNULEE', 'NOUVEL_AVIS'))
);

-- Liste d'un utilisateur, les plus recentes d'abord.
CREATE INDEX idx_notification_utilisateur ON notification (utilisateur_id, cree_le DESC, id DESC);
-- Pastille : non lues d'un utilisateur.
CREATE INDEX idx_notification_non_lue ON notification (utilisateur_id, type, cible_id)
    WHERE lue_le IS NULL;

CREATE TABLE preference_notification (
    utilisateur_id BIGINT PRIMARY KEY,
    courriel_offres BOOLEAN NOT NULL,
    courriel_messages BOOLEAN NOT NULL,
    courriel_missions BOOLEAN NOT NULL,
    modifie_le TIMESTAMPTZ,
    CONSTRAINT fk_preference_notification_utilisateur FOREIGN KEY (utilisateur_id)
        REFERENCES utilisateur (id) ON DELETE CASCADE
);
