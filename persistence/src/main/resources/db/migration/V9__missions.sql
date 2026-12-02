-- V9 : missions creees a l'acceptation d'une offre (module mission)

CREATE TABLE mission (
    id BIGSERIAL PRIMARY KEY,
    offre_id BIGINT NOT NULL,
    prix_final_centimes BIGINT NOT NULL,
    -- Adresse complete copiee a la creation : elle ne depend plus de la table adresse.
    rue VARCHAR(255) NOT NULL,
    code_postal VARCHAR(20) NOT NULL,
    ville VARCHAR(100) NOT NULL,
    pays VARCHAR(100) NOT NULL,
    date_planifiee TIMESTAMPTZ,
    date_debut TIMESTAMPTZ,
    date_fin TIMESTAMPTZ,
    statut VARCHAR(20) NOT NULL,
    -- Verrouillage optimiste : demarrer et annuler en meme temps se heurtent sur cette colonne.
    version BIGINT NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_mission_offre FOREIGN KEY (offre_id) REFERENCES offre (id),
    -- Une seule mission par offre. L'index de cette contrainte sert aussi a la liste des missions
    -- d'un utilisateur, qui part de ses offres (idx_offre_artisan) ou de ses demandes
    -- (idx_demande_client).
    CONSTRAINT uk_mission_offre UNIQUE (offre_id),
    CONSTRAINT ck_mission_prix CHECK (prix_final_centimes > 0),
    CONSTRAINT ck_mission_statut CHECK (statut IN
        ('PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'))
);
