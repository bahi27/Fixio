-- V19 : paiement en sequestre d'une mission (un par mission) et evenements recus du
-- prestataire (un par identifiant, pour ne traiter un webhook rejoue qu'une fois).
-- Aucune donnee de carte : seulement les references du prestataire.

CREATE TABLE paiement_mission (
    id BIGSERIAL PRIMARY KEY,
    mission_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    profil_artisan_id BIGINT NOT NULL,
    montant_centimes BIGINT NOT NULL,
    statut VARCHAR(20) NOT NULL,
    session_externe VARCHAR(255),
    paiement_externe VARCHAR(255),
    cree_le TIMESTAMPTZ NOT NULL,
    paye_le TIMESTAMPTZ,
    litige_le TIMESTAMPTZ,
    cloture_le TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_paiement_mission UNIQUE (mission_id),
    CONSTRAINT fk_paiement_mission FOREIGN KEY (mission_id) REFERENCES mission (id),
    CONSTRAINT fk_paiement_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_paiement_profil_artisan FOREIGN KEY (profil_artisan_id)
        REFERENCES profil_artisan (id),
    CONSTRAINT ck_paiement_montant CHECK (montant_centimes > 0),
    CONSTRAINT ck_paiement_statut CHECK (statut IN ('EN_ATTENTE', 'PAYE', 'LIBERE', 'REMBOURSE'))
);

CREATE INDEX idx_paiement_artisan ON paiement_mission (profil_artisan_id, cree_le DESC);
CREATE INDEX idx_paiement_statut ON paiement_mission (statut, cree_le DESC);
CREATE UNIQUE INDEX uk_paiement_externe ON paiement_mission (paiement_externe)
    WHERE paiement_externe IS NOT NULL;
CREATE INDEX idx_paiement_litige ON paiement_mission (cree_le DESC) WHERE litige_le IS NOT NULL;

CREATE TABLE evenement_paiement (
    id VARCHAR(255) PRIMARY KEY,
    type VARCHAR(20) NOT NULL,
    recu_le TIMESTAMPTZ NOT NULL
);
