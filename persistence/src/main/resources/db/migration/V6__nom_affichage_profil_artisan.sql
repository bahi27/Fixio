-- V6 : nom d'affichage public du profil artisan

ALTER TABLE profil_artisan ADD COLUMN nom_affichage VARCHAR(80);

-- Un profil existant ne peut pas rester sans nom : valeur neutre, l'artisan la remplacera.
UPDATE profil_artisan SET nom_affichage = 'Artisan' WHERE nom_affichage IS NULL;

ALTER TABLE profil_artisan ALTER COLUMN nom_affichage SET NOT NULL;

ALTER TABLE profil_artisan
    ADD CONSTRAINT ck_profil_artisan_nom_affichage
    CHECK (char_length(nom_affichage) BETWEEN 2 AND 80);
