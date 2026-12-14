-- V13 : moderation par l'administrateur.

-- Date du masquage d'une demande publiee ; NULL : la demande est visible des artisans.
ALTER TABLE demande ADD COLUMN masquee_le TIMESTAMPTZ;

-- Motif d'une annulation decidee par l'administrateur, lu par le client et l'artisan.
ALTER TABLE mission
    ADD COLUMN motif_annulation VARCHAR(500),
    ADD CONSTRAINT ck_mission_motif_annulation CHECK
        (motif_annulation IS NULL OR statut = 'ANNULEE');
