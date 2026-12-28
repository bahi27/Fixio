-- Photo de profil, facultative : le fichier est dans un sous-dossier prive du stockage, jamais
-- servi directement. Les trois colonnes sont remplies ensemble ou vides ensemble.
ALTER TABLE utilisateur ADD COLUMN photo_cle VARCHAR(36);
ALTER TABLE utilisateur ADD COLUMN photo_type_mime VARCHAR(20);
ALTER TABLE utilisateur ADD COLUMN photo_taille_octets BIGINT;

ALTER TABLE utilisateur ADD CONSTRAINT uq_utilisateur_photo_cle UNIQUE (photo_cle);
ALTER TABLE utilisateur ADD CONSTRAINT ck_utilisateur_photo CHECK (
    (photo_cle IS NULL AND photo_type_mime IS NULL AND photo_taille_octets IS NULL)
    OR (photo_cle IS NOT NULL AND photo_type_mime IS NOT NULL AND photo_taille_octets > 0));
