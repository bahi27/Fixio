-- V8 : suppression douce des adresses (module user)
-- Une adresse supprimee n'apparait plus pour son proprietaire, mais une acceptation en cours peut
-- encore en copier le contenu dans la mission.

ALTER TABLE adresse ADD COLUMN supprimee_le TIMESTAMPTZ;
