-- V16 : avis du client sur l'artisan d'une mission terminee. Un seul avis par mission.

CREATE TABLE avis (
    id BIGSERIAL PRIMARY KEY,
    mission_id BIGINT NOT NULL,
    profil_artisan_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    note SMALLINT NOT NULL,
    commentaire VARCHAR(500),
    cree_le TIMESTAMPTZ NOT NULL,
    masque_le TIMESTAMPTZ,
    CONSTRAINT uk_avis_mission UNIQUE (mission_id),
    CONSTRAINT fk_avis_mission FOREIGN KEY (mission_id) REFERENCES mission (id),
    CONSTRAINT fk_avis_profil_artisan FOREIGN KEY (profil_artisan_id)
        REFERENCES profil_artisan (id),
    CONSTRAINT fk_avis_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    CONSTRAINT ck_avis_note CHECK (note BETWEEN 1 AND 5)
);

-- Avis visibles d'un artisan, les plus recents d'abord (profil, moyenne).
CREATE INDEX idx_avis_artisan ON avis (profil_artisan_id, cree_le DESC) WHERE masque_le IS NULL;
CREATE INDEX idx_avis_client ON avis (client_id);
