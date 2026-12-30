-- Fiche preparee par l'administrateur : l'artisan la confirme par un lien recu par SMS.
CREATE TABLE invitation_artisan (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empreinte VARCHAR(255) NOT NULL UNIQUE,
    numero_siret VARCHAR(14) NOT NULL UNIQUE,
    telephone VARCHAR(30) NOT NULL,
    nom_affichage VARCHAR(80) NOT NULL,
    ville_intervention VARCHAR(100) NOT NULL,
    specialite_id BIGINT NOT NULL REFERENCES specialite (id),
    expire_le TIMESTAMPTZ NOT NULL
);
