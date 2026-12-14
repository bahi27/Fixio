-- V20 : verrou des taches planifiees, partage par toutes les instances de l'application.
-- Une instance prend le bail d'une tache tant que la date "jusqua" est passee ; la base
-- departage les instances qui essaient au meme moment.
CREATE TABLE verrou_tache (
    nom      VARCHAR(60)  PRIMARY KEY,
    jusqua   TIMESTAMPTZ  NOT NULL,
    instance VARCHAR(120) NOT NULL
);
