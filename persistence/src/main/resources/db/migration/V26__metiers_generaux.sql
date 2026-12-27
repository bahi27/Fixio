-- V26 : le client et l'artisan choisissent un metier general, un par categorie.
-- Chaque categorie recoit un metier general a son nom. Les metiers precis restent : demandes et
-- profils existants gardent leurs references, et un artisan voit toutes les demandes des
-- categories de ses metiers (regle dans ProfilArtisanService).

ALTER TABLE specialite ADD COLUMN generale BOOLEAN NOT NULL DEFAULT false;

-- Un metier precis qui porte deja le nom de sa categorie devient son metier general.
INSERT INTO specialite (categorie_id, nom, description, generale, cree_le, modifie_le)
SELECT id, nom, description, true, now(), now()
FROM categorie_metier
ON CONFLICT ON CONSTRAINT uk_specialite_categorie_nom DO UPDATE SET generale = true;
