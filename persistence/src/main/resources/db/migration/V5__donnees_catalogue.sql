-- V5 : categories et specialites de depart, pour que la recherche soit utilisable
-- des l'installation. Les identifiants restent generes par la base.

INSERT INTO categorie_metier (nom, description, cree_le, modifie_le)
VALUES
    ('Plomberie', 'Installation et reparation des reseaux d''eau', now(), now()),
    ('Electricite', 'Installation et depannage electrique', now(), now()),
    ('Serrurerie', 'Ouverture de porte, serrures et blindage', now(), now()),
    ('Menuiserie', 'Fenetres, portes et parquets', now(), now()),
    ('Peinture', 'Peinture interieure, enduits et lissage', now(), now()),
    ('Maconnerie', 'Murs, cloisons et terrasses', now(), now());

INSERT INTO specialite (categorie_id, nom, description, cree_le, modifie_le)
SELECT categorie.id, specialite.nom, specialite.description, now(), now()
FROM (
    VALUES
        ('Plomberie', 'Fuite d''eau', 'Recherche et reparation d''une fuite'),
        ('Plomberie', 'Installation sanitaire', 'Pose de sanitaires et de reseaux'),
        ('Plomberie', 'Debouchage', 'Debouchage de canalisation'),
        ('Plomberie', 'Chauffe-eau', 'Pose et remplacement de chauffe-eau'),
        ('Electricite', 'Depannage electrique', 'Panne, court-circuit, disjoncteur'),
        ('Electricite', 'Mise aux normes', 'Mise en conformite d''une installation'),
        ('Electricite', 'Tableau electrique', 'Pose et remplacement de tableau'),
        ('Serrurerie', 'Ouverture de porte', 'Ouverture sans degat'),
        ('Serrurerie', 'Changement de serrure', 'Remplacement de serrure ou cylindre'),
        ('Serrurerie', 'Blindage de porte', 'Renforcement d''une porte d''entree'),
        ('Menuiserie', 'Pose de fenetres', 'Fenetres et portes-fenetres'),
        ('Menuiserie', 'Porte interieure', 'Pose et ajustement de porte'),
        ('Menuiserie', 'Parquet', 'Pose et poncage de parquet'),
        ('Peinture', 'Peinture interieure', 'Murs et plafonds'),
        ('Peinture', 'Enduit et lissage', 'Preparation des supports'),
        ('Maconnerie', 'Mur et cloison', 'Montee de mur et de cloison'),
        ('Maconnerie', 'Terrasse', 'Creation de terrasse')
) AS specialite (categorie, nom, description)
JOIN categorie_metier AS categorie ON categorie.nom = specialite.categorie;
