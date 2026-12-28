-- Changer d'adresse e-mail : le lien part a la nouvelle adresse, qui attend dans le jeton.
-- L'ancienne adresse reste celle du compte tant que le lien n'est pas suivi.
ALTER TABLE jeton_courriel ADD COLUMN email_cible VARCHAR(255);

ALTER TABLE jeton_courriel DROP CONSTRAINT ck_jeton_courriel_usage;
ALTER TABLE jeton_courriel ADD CONSTRAINT ck_jeton_courriel_usage CHECK (usage IN
    ('CONFIRMATION_EMAIL', 'REINITIALISATION_MOT_DE_PASSE', 'CHANGEMENT_EMAIL'));
