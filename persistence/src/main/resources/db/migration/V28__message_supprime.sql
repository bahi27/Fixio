-- L'auteur d'un message peut le supprimer : la date garde la trace, le texte est efface.
ALTER TABLE message_mission ADD COLUMN supprime_le TIMESTAMPTZ;
