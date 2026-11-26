-- V4 : catalogue des metiers et profils artisans

CREATE TABLE categorie_metier (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    description TEXT,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_categorie_metier_nom UNIQUE (nom)
);

CREATE TABLE specialite (
    id BIGSERIAL PRIMARY KEY,
    categorie_id BIGINT NOT NULL,
    nom VARCHAR(100) NOT NULL,
    description TEXT,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_specialite_categorie FOREIGN KEY (categorie_id) REFERENCES categorie_metier (id),
    CONSTRAINT uk_specialite_categorie_nom UNIQUE (categorie_id, nom)
);

CREATE TABLE profil_artisan (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    numero_siret VARCHAR(14) NOT NULL,
    ville_intervention VARCHAR(100) NOT NULL,
    ville_normalisee VARCHAR(100) NOT NULL,
    description TEXT,
    disponible BOOLEAN NOT NULL,
    statut_verification VARCHAR(20) NOT NULL,
    note_moyenne DOUBLE PRECISION NOT NULL,
    nombre_avis INTEGER NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_profil_artisan_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id),
    CONSTRAINT uk_profil_artisan_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT uk_profil_artisan_siret UNIQUE (numero_siret),
    CONSTRAINT ck_profil_artisan_note CHECK (note_moyenne >= 0 AND note_moyenne <= 5),
    CONSTRAINT ck_profil_artisan_nombre_avis CHECK (nombre_avis >= 0)
);

-- Recherche publique : seuls les profils verifies, filtres par ville d'intervention.
CREATE INDEX idx_profil_artisan_recherche
    ON profil_artisan (statut_verification, ville_normalisee);

CREATE TABLE artisan_specialite (
    id BIGSERIAL PRIMARY KEY,
    profil_artisan_id BIGINT NOT NULL,
    specialite_id BIGINT NOT NULL,
    tarif_horaire_indicatif_centimes BIGINT NOT NULL,
    annees_experience INTEGER NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_artisan_specialite_profil FOREIGN KEY (profil_artisan_id)
        REFERENCES profil_artisan (id) ON DELETE CASCADE,
    CONSTRAINT fk_artisan_specialite_specialite FOREIGN KEY (specialite_id)
        REFERENCES specialite (id),
    CONSTRAINT uk_artisan_specialite UNIQUE (profil_artisan_id, specialite_id),
    CONSTRAINT ck_artisan_specialite_tarif CHECK (tarif_horaire_indicatif_centimes > 0),
    CONSTRAINT ck_artisan_specialite_experience CHECK (annees_experience >= 0)
);

CREATE INDEX idx_artisan_specialite_specialite ON artisan_specialite (specialite_id);
