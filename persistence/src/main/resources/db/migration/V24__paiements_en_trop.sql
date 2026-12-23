-- V24 : argent recu sans pouvoir payer la mission (second paiement, montant inattendu).
-- Il est rendu au client ; un echec du remboursement se relance depuis l'administration.
-- La reference unique du paiement chez le prestataire empeche de relever deux fois le meme.

CREATE TABLE paiement_en_trop (
    id BIGSERIAL PRIMARY KEY,
    paiement_id BIGINT NOT NULL,
    paiement_externe VARCHAR(255) NOT NULL,
    montant_centimes BIGINT NOT NULL,
    devise VARCHAR(3) NOT NULL,
    motif VARCHAR(20) NOT NULL,
    statut VARCHAR(20) NOT NULL,
    tentatives INTEGER NOT NULL DEFAULT 0,
    cree_le TIMESTAMPTZ NOT NULL,
    rembourse_le TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_paiement_en_trop_externe UNIQUE (paiement_externe),
    CONSTRAINT fk_paiement_en_trop_paiement FOREIGN KEY (paiement_id)
        REFERENCES paiement_mission (id),
    CONSTRAINT ck_paiement_en_trop_motif CHECK (motif IN ('SECOND_PAIEMENT', 'MONTANT_INATTENDU')),
    CONSTRAINT ck_paiement_en_trop_statut CHECK (statut IN ('A_REMBOURSER', 'REMBOURSE')),
    CONSTRAINT ck_paiement_en_trop_tentatives CHECK (tentatives >= 0)
);

CREATE INDEX idx_paiement_en_trop_cree ON paiement_en_trop (cree_le DESC, id DESC);
CREATE INDEX idx_paiement_en_trop_paiement ON paiement_en_trop (paiement_id);
