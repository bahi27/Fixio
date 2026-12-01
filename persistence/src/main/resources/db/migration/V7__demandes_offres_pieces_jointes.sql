-- V7 : demandes des clients, pieces jointes et offres des artisans (module request)

CREATE TABLE demande (
    id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL,
    specialite_id BIGINT NOT NULL,
    -- Pas de cle etrangere : la ville et le code postal sont copies, la demande survit a la
    -- suppression de l'adresse.
    adresse_id BIGINT NOT NULL,
    code_postal VARCHAR(10) NOT NULL,
    ville VARCHAR(100) NOT NULL,
    titre VARCHAR(120) NOT NULL,
    description VARCHAR(5000) NOT NULL,
    budget_min_centimes BIGINT NOT NULL,
    budget_max_centimes BIGINT NOT NULL,
    urgence VARCHAR(20) NOT NULL,
    date_intervention_souhaitee TIMESTAMPTZ NOT NULL,
    statut VARCHAR(20) NOT NULL,
    -- Verrouillage optimiste : deux acceptations simultanees se heurtent sur cette colonne.
    version BIGINT NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_demande_client FOREIGN KEY (client_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_demande_specialite FOREIGN KEY (specialite_id) REFERENCES specialite (id),
    CONSTRAINT ck_demande_budget CHECK (budget_min_centimes > 0
        AND budget_max_centimes >= budget_min_centimes),
    CONSTRAINT ck_demande_urgence CHECK (urgence IN ('FAIBLE', 'NORMALE', 'URGENTE')),
    CONSTRAINT ck_demande_statut CHECK (statut IN
        ('BROUILLON', 'PUBLIEE', 'ATTRIBUEE', 'TERMINEE', 'ANNULEE'))
);

-- Liste des demandes d'un client, les plus recentes d'abord.
CREATE INDEX idx_demande_client ON demande (client_id, cree_le);

-- Demandes publiees vues par un artisan : filtre statut + specialite, tri par date de creation.
CREATE INDEX idx_demande_publiees ON demande (statut, specialite_id, cree_le);

CREATE TABLE piece_jointe (
    id BIGSERIAL PRIMARY KEY,
    demande_id BIGINT NOT NULL,
    nom_fichier VARCHAR(100) NOT NULL,
    cle_stockage VARCHAR(36) NOT NULL,
    type_mime VARCHAR(20) NOT NULL,
    taille_octets BIGINT NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_piece_jointe_demande FOREIGN KEY (demande_id) REFERENCES demande (id),
    CONSTRAINT uk_piece_jointe_cle UNIQUE (cle_stockage),
    CONSTRAINT ck_piece_jointe_type CHECK (type_mime IN ('image/jpeg', 'image/png', 'image/webp')),
    CONSTRAINT ck_piece_jointe_taille CHECK (taille_octets > 0 AND taille_octets <= 5242880)
);

CREATE INDEX idx_piece_jointe_demande ON piece_jointe (demande_id);

CREATE TABLE offre (
    id BIGSERIAL PRIMARY KEY,
    demande_id BIGINT NOT NULL,
    artisan_id BIGINT NOT NULL,
    prix_propose_centimes BIGINT NOT NULL,
    description VARCHAR(2000),
    duree_estimee_heures DOUBLE PRECISION NOT NULL,
    date_expiration TIMESTAMPTZ NOT NULL,
    statut VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL,
    cree_le TIMESTAMPTZ NOT NULL,
    modifie_le TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_offre_demande FOREIGN KEY (demande_id) REFERENCES demande (id),
    CONSTRAINT fk_offre_artisan FOREIGN KEY (artisan_id) REFERENCES profil_artisan (id),
    -- Une seule offre par artisan et par demande, quel que soit son statut (RETIREE comprise).
    CONSTRAINT uk_offre_demande_artisan UNIQUE (demande_id, artisan_id),
    CONSTRAINT ck_offre_prix CHECK (prix_propose_centimes > 0
        AND prix_propose_centimes <= 10000000),
    CONSTRAINT ck_offre_duree CHECK (duree_estimee_heures > 0),
    CONSTRAINT ck_offre_statut CHECK (statut IN
        ('EN_ATTENTE', 'ACCEPTEE', 'REFUSEE', 'RETIREE', 'EXPIREE'))
);

-- Offres d'un artisan, les plus recentes d'abord.
CREATE INDEX idx_offre_artisan ON offre (artisan_id, cree_le);

-- Tache planifiee : offres EN_ATTENTE dont la date d'expiration est passee.
CREATE INDEX idx_offre_expiration ON offre (statut, date_expiration);
