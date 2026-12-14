-- V14 : confirmation de l'adresse email, jetons envoyes par courriel, suppression de compte (RGPD).

ALTER TABLE utilisateur ADD COLUMN email_confirme_le TIMESTAMPTZ;

-- Jetons a usage unique envoyes par email (confirmation d'adresse, mot de passe oublie).
-- Seule l'empreinte SHA-256 du jeton est conservee, jamais le jeton lui-meme.
CREATE TABLE jeton_courriel (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    usage VARCHAR(40) NOT NULL,
    empreinte VARCHAR(64) NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    expire_le TIMESTAMPTZ NOT NULL,
    utilise_le TIMESTAMPTZ,
    CONSTRAINT uk_jeton_courriel_empreinte UNIQUE (empreinte),
    CONSTRAINT fk_jeton_courriel_utilisateur FOREIGN KEY (utilisateur_id)
        REFERENCES utilisateur (id) ON DELETE CASCADE,
    CONSTRAINT ck_jeton_courriel_usage CHECK (usage IN
        ('CONFIRMATION_EMAIL', 'REINITIALISATION_MOT_DE_PASSE'))
);

CREATE INDEX idx_jeton_courriel_utilisateur ON jeton_courriel (utilisateur_id, usage);

-- Un compte supprime garde son profil artisan (historique des offres) mais perd son SIRET.
ALTER TABLE profil_artisan ALTER COLUMN numero_siret DROP NOT NULL;
