-- V25 : paiement direct entre client et artisan, sans le site.
-- L'artisan dit comment il accepte d'etre paye ; client et artisan declarent chacun leur part.
-- Les lignes existantes gardent leurs valeurs : aucun moyen choisi, aucune declaration.

-- Noms de MoyenPaiement separes par des virgules, par exemple 'VIREMENT,CHEQUE'.
ALTER TABLE profil_artisan ADD COLUMN moyens_paiement VARCHAR(100) NOT NULL DEFAULT '';

ALTER TABLE mission ADD COLUMN paiement_envoye_le TIMESTAMPTZ;
ALTER TABLE mission ADD COLUMN paiement_recu_le TIMESTAMPTZ;
