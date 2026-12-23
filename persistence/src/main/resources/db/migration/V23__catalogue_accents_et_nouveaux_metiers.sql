-- V23 : accents du catalogue de depart et nouveaux domaines.
-- Les identifiants ne changent pas : demandes et profils d'artisans gardent leurs references.
-- Un nom ou une description modifie depuis par un administrateur n'est pas touche, et un
-- domaine qu'il a deja cree sous le meme nom est garde tel quel (ON CONFLICT DO NOTHING).

UPDATE categorie_metier AS categorie
SET nom = correction.nom,
    description = CASE WHEN categorie.description = correction.ancienne_description
                       THEN correction.description ELSE categorie.description END,
    modifie_le = now()
FROM (
    VALUES
        ('Plomberie', 'Plomberie', 'Installation et reparation des reseaux d''eau',
         'Installation et réparation des réseaux d''eau'),
        ('Electricite', 'Électricité', 'Installation et depannage electrique',
         'Installation et dépannage électrique'),
        ('Menuiserie', 'Menuiserie', 'Fenetres, portes et parquets', 'Fenêtres, portes et parquets'),
        ('Peinture', 'Peinture', 'Peinture interieure, enduits et lissage',
         'Peinture intérieure, enduits et lissage'),
        ('Maconnerie', 'Maçonnerie', 'Murs, cloisons et terrasses', 'Murs, cloisons et terrasses')
) AS correction (ancien_nom, nom, ancienne_description, description)
WHERE categorie.nom = correction.ancien_nom
  AND NOT EXISTS (
      SELECT 1 FROM categorie_metier AS autre
      WHERE autre.nom = correction.nom AND autre.id <> categorie.id
  );

UPDATE specialite
SET nom = correction.nom,
    description = CASE WHEN specialite.description = correction.ancienne_description
                       THEN correction.description ELSE specialite.description END,
    modifie_le = now()
FROM (
    VALUES
        ('Fuite d''eau', 'Fuite d''eau', 'Recherche et reparation d''une fuite',
         'Recherche et réparation d''une fuite'),
        ('Installation sanitaire', 'Installation sanitaire', 'Pose de sanitaires et de reseaux',
         'Pose de sanitaires et de réseaux'),
        ('Debouchage', 'Débouchage', 'Debouchage de canalisation', 'Débouchage de canalisation'),
        ('Mise aux normes', 'Mise aux normes', 'Mise en conformite d''une installation',
         'Mise en conformité d''une installation'),
        ('Depannage electrique', 'Dépannage électrique', 'Panne, court-circuit, disjoncteur',
         'Panne, court-circuit, disjoncteur'),
        ('Tableau electrique', 'Tableau électrique', 'Pose et remplacement de tableau',
         'Pose et remplacement de tableau'),
        ('Ouverture de porte', 'Ouverture de porte', 'Ouverture sans degat', 'Ouverture sans dégât'),
        ('Blindage de porte', 'Blindage de porte', 'Renforcement d''une porte d''entree',
         'Renforcement d''une porte d''entrée'),
        ('Pose de fenetres', 'Pose de fenêtres', 'Fenetres et portes-fenetres',
         'Fenêtres et portes-fenêtres'),
        ('Porte interieure', 'Porte intérieure', 'Pose et ajustement de porte',
         'Pose et ajustement de porte'),
        ('Parquet', 'Parquet', 'Pose et poncage de parquet', 'Pose et ponçage de parquet'),
        ('Peinture interieure', 'Peinture intérieure', 'Murs et plafonds', 'Murs et plafonds'),
        ('Enduit et lissage', 'Enduit et lissage', 'Preparation des supports',
         'Préparation des supports'),
        ('Mur et cloison', 'Mur et cloison', 'Montee de mur et de cloison',
         'Montée de mur et de cloison'),
        ('Terrasse', 'Terrasse', 'Creation de terrasse', 'Création de terrasse')
) AS correction (ancien_nom, nom, ancienne_description, description)
WHERE specialite.nom = correction.ancien_nom
  AND NOT EXISTS (
      SELECT 1 FROM specialite AS autre
      WHERE autre.categorie_id = specialite.categorie_id
        AND autre.nom = correction.nom AND autre.id <> specialite.id
  );

INSERT INTO categorie_metier (nom, description, cree_le, modifie_le)
SELECT nom, description, now(), now()
FROM (
    VALUES
        ('Chauffage', 'Chaudières, radiateurs et pompes à chaleur'),
        ('Électroménager', 'Réparation des appareils de la maison'),
        ('Vitrerie', 'Vitres, miroirs et double vitrage'),
        ('Carrelage et sols', 'Carrelage, faïence et revêtements de sol'),
        ('Toiture', 'Couverture, gouttières et étanchéité'),
        ('Jardinage', 'Entretien des jardins et des haies'),
        ('Nettoyage', 'Ménage et nettoyage de locaux'),
        ('Informatique', 'Dépannage informatique à domicile'),
        ('Déménagement', 'Transport et manutention')
) AS nouvelle (nom, description)
ON CONFLICT (nom) DO NOTHING;

INSERT INTO specialite (categorie_id, nom, description, cree_le, modifie_le)
SELECT categorie.id, nouvelle.nom, nouvelle.description, now(), now()
FROM (
    VALUES
        ('Chauffage', 'Entretien de chaudière', 'Entretien annuel et réglage'),
        ('Chauffage', 'Dépannage de chauffage', 'Chaudière ou radiateurs en panne'),
        ('Chauffage', 'Pose de radiateur', 'Ajout ou remplacement de radiateur'),
        ('Chauffage', 'Pompe à chaleur', 'Pose et entretien de pompe à chaleur'),
        ('Électroménager', 'Lave-linge', 'Réparation de lave-linge'),
        ('Électroménager', 'Lave-vaisselle', 'Réparation de lave-vaisselle'),
        ('Électroménager', 'Réfrigérateur', 'Réparation de réfrigérateur ou congélateur'),
        ('Électroménager', 'Four et plaques', 'Réparation de four et de plaques de cuisson'),
        ('Vitrerie', 'Remplacement de vitre', 'Vitre cassée ou fêlée'),
        ('Vitrerie', 'Double vitrage', 'Pose de double vitrage'),
        ('Vitrerie', 'Miroir sur mesure', 'Découpe et pose de miroir'),
        ('Carrelage et sols', 'Pose de carrelage', 'Carrelage de sol'),
        ('Carrelage et sols', 'Faïence murale', 'Faïence de cuisine et de salle de bains'),
        ('Carrelage et sols', 'Sol souple', 'Vinyle, lino et moquette'),
        ('Toiture', 'Réparation de toiture', 'Tuiles cassées et fuites de toit'),
        ('Toiture', 'Gouttières', 'Nettoyage et pose de gouttières'),
        ('Toiture', 'Démoussage', 'Nettoyage et traitement du toit'),
        ('Jardinage', 'Tonte de pelouse', 'Tonte et ramassage'),
        ('Jardinage', 'Taille de haies', 'Taille et évacuation des déchets verts'),
        ('Jardinage', 'Élagage', 'Élagage et abattage d''arbres'),
        ('Nettoyage', 'Ménage à domicile', 'Ménage régulier ou ponctuel'),
        ('Nettoyage', 'Nettoyage de fin de chantier', 'Remise en état après travaux'),
        ('Nettoyage', 'Nettoyage de vitres', 'Vitres et baies vitrées'),
        ('Informatique', 'Dépannage d''ordinateur', 'Ordinateur lent ou en panne'),
        ('Informatique', 'Internet et wifi', 'Installation de box et de wifi'),
        ('Informatique', 'Récupération de données', 'Fichiers perdus ou disque abîmé'),
        ('Déménagement', 'Déménagement', 'Déménagement d''un logement'),
        ('Déménagement', 'Montage de meubles', 'Montage et démontage de meubles'),
        ('Déménagement', 'Transport d''objets encombrants', 'Transport d''un objet lourd ou volumineux')
) AS nouvelle (categorie, nom, description)
JOIN categorie_metier AS categorie ON categorie.nom = nouvelle.categorie
ON CONFLICT (categorie_id, nom) DO NOTHING;
