-- V12 : documents envoyes par un artisan pour sa verification (espace de stockage prive).

CREATE TABLE document_verification (
    id BIGSERIAL PRIMARY KEY,
    profil_artisan_id BIGINT NOT NULL,
    -- Nom d'origine nettoye, pour l'affichage seulement.
    nom_fichier VARCHAR(100) NOT NULL,
    cle_stockage VARCHAR(36) NOT NULL,
    type_mime VARCHAR(30) NOT NULL,
    taille_octets BIGINT NOT NULL,
    envoye_le TIMESTAMPTZ NOT NULL,
    -- Fixee a la decision de l'administrateur : le fichier et la ligne disparaissent apres.
    supprimer_apres TIMESTAMPTZ,
    CONSTRAINT fk_document_verification_profil FOREIGN KEY (profil_artisan_id)
        REFERENCES profil_artisan (id),
    CONSTRAINT uk_document_verification_cle UNIQUE (cle_stockage),
    CONSTRAINT ck_document_verification_taille CHECK (taille_octets > 0
        AND taille_octets <= 5242880),
    CONSTRAINT ck_document_verification_type CHECK (type_mime IN
        ('image/jpeg', 'image/png', 'application/pdf'))
);

CREATE INDEX idx_document_verification_profil ON document_verification (profil_artisan_id);
CREATE INDEX idx_document_verification_suppression ON document_verification (supprimer_apres)
    WHERE supprimer_apres IS NOT NULL;
