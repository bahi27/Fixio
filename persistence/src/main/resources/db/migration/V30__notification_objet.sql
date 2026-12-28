-- L'objet precis d'une notification : l'offre recue ou le message ecrit.
-- Le site relit l'offre ou le message a l'affichage, avec les droits du lecteur : rien n'est copie.
ALTER TABLE notification ADD COLUMN objet_id BIGINT;

-- Supprimer ou masquer un message efface ses notifications.
CREATE INDEX idx_notification_type_objet ON notification (type, objet_id);
