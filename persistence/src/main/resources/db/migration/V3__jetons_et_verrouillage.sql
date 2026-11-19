-- V3 : jetons d'authentification et suivi des echecs de connexion

ALTER TABLE utilisateur ADD COLUMN nb_echecs_connexion INTEGER NOT NULL DEFAULT 0;

ALTER TABLE utilisateur ADD COLUMN verrouille_jusqua TIMESTAMPTZ;

CREATE TABLE jeton (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    empreinte VARCHAR(64) NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    expire_le TIMESTAMPTZ NOT NULL,
    revoque_le TIMESTAMPTZ,
    CONSTRAINT uk_jeton_empreinte UNIQUE (empreinte),
    CONSTRAINT fk_jeton_utilisateur FOREIGN KEY (utilisateur_id)
        REFERENCES utilisateur (id) ON DELETE CASCADE
);

CREATE INDEX idx_jeton_utilisateur ON jeton (utilisateur_id);

CREATE INDEX idx_jeton_expire_le ON jeton (expire_le);
