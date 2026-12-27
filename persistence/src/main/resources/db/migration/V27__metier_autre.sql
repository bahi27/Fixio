-- Le metier Autre : une categorie et son metier general, pour tout besoin hors catalogue.
-- Une precision du client (ou de l'artisan) remplace alors le nom du metier a l'ecran.
INSERT INTO categorie_metier (nom, description, cree_le, modifie_le)
SELECT 'Autre', 'Tout autre besoin', now(), now()
WHERE NOT EXISTS (SELECT 1 FROM categorie_metier WHERE nom = 'Autre');

INSERT INTO specialite (categorie_id, nom, description, generale, cree_le, modifie_le)
SELECT id, 'Autre', 'Tout autre besoin', true, now(), now()
FROM categorie_metier WHERE nom = 'Autre'
ON CONFLICT ON CONSTRAINT uk_specialite_categorie_nom DO UPDATE SET generale = true;

ALTER TABLE demande ADD COLUMN precision_metier VARCHAR(100);
ALTER TABLE artisan_specialite ADD COLUMN precision_metier VARCHAR(100);
