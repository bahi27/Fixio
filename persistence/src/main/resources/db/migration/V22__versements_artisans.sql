-- V22 : versements aux artisans (Stripe Connect). Aucune donnee d'identite ni bancaire :
-- seulement l'identifiant du compte de l'artisan chez le prestataire et son etat.

CREATE TABLE compte_versement (
    id BIGSERIAL PRIMARY KEY,
    profil_artisan_id BIGINT NOT NULL,
    compte_externe VARCHAR(255) NOT NULL,
    etat VARCHAR(20) NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    etat_le TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_compte_versement_profil UNIQUE (profil_artisan_id),
    CONSTRAINT uk_compte_versement_externe UNIQUE (compte_externe),
    CONSTRAINT fk_compte_versement_profil FOREIGN KEY (profil_artisan_id)
        REFERENCES profil_artisan (id),
    CONSTRAINT ck_compte_versement_etat CHECK (etat IN ('EN_ATTENTE', 'ACTIF', 'RESTREINT'))
);

CREATE INDEX idx_compte_versement_etat ON compte_versement (etat, cree_le DESC);

-- Un seul transfert par mission et par paiement : la contrainte rend un double versement
-- impossible, meme si deux instances liberent les fonds en meme temps.
CREATE TABLE transfert_artisan (
    id BIGSERIAL PRIMARY KEY,
    paiement_id BIGINT NOT NULL,
    mission_id BIGINT NOT NULL,
    profil_artisan_id BIGINT NOT NULL,
    montant_brut_centimes BIGINT NOT NULL,
    commission_centimes BIGINT NOT NULL,
    statut VARCHAR(20) NOT NULL,
    transfert_externe VARCHAR(255),
    tentatives INTEGER NOT NULL DEFAULT 0,
    derniere_erreur VARCHAR(120),
    cree_le TIMESTAMPTZ NOT NULL,
    tente_le TIMESTAMPTZ,
    cloture_le TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_transfert_mission UNIQUE (mission_id),
    CONSTRAINT uk_transfert_paiement UNIQUE (paiement_id),
    CONSTRAINT fk_transfert_paiement FOREIGN KEY (paiement_id) REFERENCES paiement_mission (id),
    CONSTRAINT fk_transfert_mission FOREIGN KEY (mission_id) REFERENCES mission (id),
    CONSTRAINT fk_transfert_profil FOREIGN KEY (profil_artisan_id) REFERENCES profil_artisan (id),
    CONSTRAINT ck_transfert_montants CHECK (
        commission_centimes >= 0 AND commission_centimes < montant_brut_centimes),
    CONSTRAINT ck_transfert_tentatives CHECK (tentatives >= 0),
    CONSTRAINT ck_transfert_statut CHECK (statut IN (
        'EN_ATTENTE_COMPTE', 'EN_COURS', 'A_RELANCER', 'EFFECTUE', 'ANNULE'))
);

CREATE INDEX idx_transfert_artisan ON transfert_artisan (profil_artisan_id, cree_le DESC);
CREATE INDEX idx_transfert_statut ON transfert_artisan (statut, cree_le DESC);
CREATE UNIQUE INDEX uk_transfert_externe ON transfert_artisan (transfert_externe)
    WHERE transfert_externe IS NOT NULL;
