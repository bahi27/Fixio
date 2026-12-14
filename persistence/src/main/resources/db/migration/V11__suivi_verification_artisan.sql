-- V11 : suivi de la verification d'un artisan (controle de l'annuaire, motif de refus, decision).

ALTER TABLE profil_artisan
    ADD COLUMN resultat_annuaire VARCHAR(20) NOT NULL DEFAULT 'NON_CONTROLE',
    -- Visible de l'artisan : il sait pourquoi son profil est refuse.
    ADD COLUMN motif_refus VARCHAR(500),
    -- Date de la decision de l'administrateur ; les documents sont supprimes apres ce jour.
    ADD COLUMN decide_le TIMESTAMPTZ,
    ADD CONSTRAINT ck_profil_artisan_annuaire CHECK (resultat_annuaire IN
        ('ACTIF', 'FERME', 'INTROUVABLE', 'NON_CONTROLE'));
