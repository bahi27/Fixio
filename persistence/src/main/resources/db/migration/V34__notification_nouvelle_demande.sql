-- Un artisan est prevenu quand une demande de son metier est publiee dans sa ville.
ALTER TABLE notification DROP CONSTRAINT ck_notification_type;
ALTER TABLE notification ADD CONSTRAINT ck_notification_type CHECK (type IN ('NOUVELLE_DEMANDE',
    'NOUVELLE_OFFRE', 'OFFRE_ACCEPTEE', 'NOUVEAU_MESSAGE', 'MISSION_PLANIFIEE', 'MISSION_DEMARREE',
    'MISSION_TERMINEE', 'MISSION_ANNULEE', 'NOUVEL_AVIS'));
