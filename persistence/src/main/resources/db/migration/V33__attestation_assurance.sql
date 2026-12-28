-- L'attestation d'assurance suit le meme envoi prive que les documents de verification, mais elle
-- s'envoie a tout moment et n'est pas supprimee apres la decision.
ALTER TABLE document_verification ADD COLUMN assurance BOOLEAN NOT NULL DEFAULT FALSE;
