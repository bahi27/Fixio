-- Jeu de donnees volumineux pour la mesure des index (base jetable "mesure").
SET synchronous_commit = off;
\set C 20000
\set A 5000
\set D 200000
INSERT INTO utilisateur (id, email, mot_de_passe_hash, nom, prenom, role, statut, cree_le, modifie_le)
SELECT 1000000 + g, 'client' || g || '@mesure.test', 'x', 'Nom', 'Prenom', 'CLIENT', 'ACTIF', now(), now()
FROM generate_series(1, :C) g;
INSERT INTO utilisateur (id, email, mot_de_passe_hash, nom, prenom, role, statut, cree_le, modifie_le)
SELECT 2000000 + g, 'artisan' || g || '@mesure.test', 'x', 'Nom', 'Prenom', 'ARTISAN', 'ACTIF', now(), now()
FROM generate_series(1, :A) g;
INSERT INTO profil_artisan (id, utilisateur_id, ville_intervention, ville_normalisee, disponible,
  statut_verification, note_moyenne, nombre_avis, cree_le, modifie_le, nom_affichage)
SELECT 2000000 + g, 2000000 + g, 'Lyon', 'lyon', true, 'VERIFIE', 0, 0, now(), now(), 'Artisan ' || g
FROM generate_series(1, :A) g;
INSERT INTO adresse (id, utilisateur_id, rue, code_postal, ville, pays, par_defaut, cree_le, modifie_le)
SELECT 1000000 + g, 1000000 + g, '1 rue A', '69001', 'Lyon', 'France', true, now(), now()
FROM generate_series(1, :C) g;
INSERT INTO demande (id, client_id, specialite_id, adresse_id, code_postal, ville, titre, description,
  budget_min_centimes, budget_max_centimes, urgence, date_intervention_souhaitee, statut, version,
  cree_le, modifie_le)
SELECT 1000000 + g, 1000000 + (g % :C) + 1, (g % 17) + 1, 1000000 + (g % :C) + 1, '69001', 'Lyon',
  'Demande ' || g, 'Description', 1000, 2000, 'NORMALE',
  now() + ((g % 60) - 20) * interval '1 day',
  (ARRAY['TERMINEE','TERMINEE','ANNULEE','PUBLIEE','ATTRIBUEE','BROUILLON','TERMINEE','PUBLIEE','ANNULEE','TERMINEE'])[(g % 10) + 1],
  0, now() - (g % 400) * interval '1 day', now() - (g % 400) * interval '1 day'
FROM generate_series(1, :D) g;
-- Trois offres par demande, d'artisans differents.
INSERT INTO offre (id, demande_id, artisan_id, prix_propose_centimes, duree_estimee_heures,
  date_expiration, statut, version, cree_le, modifie_le)
SELECT 3000000 + (d - 1000000) * 3 + k, d, 2000000 + ((d * 7 + k * 1013) % :A) + 1, 1500, 2,
  now() + ((d % 30) - 10) * interval '1 day',
  CASE WHEN k = 0 AND (d % 10) IN (0, 1, 4, 6, 9) THEN 'ACCEPTEE'
       WHEN (d % 10) IN (3, 7) THEN 'EN_ATTENTE' ELSE 'REFUSEE' END,
  0, now() - (d % 400) * interval '1 day', now()
FROM generate_series(1000001, 1000000 + :D) d, generate_series(0, 2) k;
INSERT INTO mission (id, offre_id, prix_final_centimes, rue, code_postal, ville, pays, statut, version,
  cree_le, modifie_le)
SELECT 4000000 + row_number() OVER (), o.id, 1500, '1 rue A', '69001', 'Lyon', 'France',
  CASE WHEN d.statut = 'ATTRIBUEE' THEN 'PLANIFIEE' WHEN d.statut = 'ANNULEE' THEN 'ANNULEE' ELSE 'TERMINEE' END,
  0, o.cree_le, now()
FROM offre o JOIN demande d ON d.id = o.demande_id WHERE o.statut = 'ACCEPTEE' AND o.id >= 3000000;
UPDATE mission SET motif_annulation = 'Annulee' WHERE statut = 'ANNULEE';
INSERT INTO notification (id, utilisateur_id, type, cible_id, cree_le, lue_le)
SELECT 5000000 + g, 1000000 + (g % :C) + 1, 'NOUVELLE_OFFRE', 1000000 + (g % :D) + 1,
  now() - (g % 300) * interval '1 hour', CASE WHEN g % 5 = 0 THEN NULL ELSE now() END
FROM generate_series(1, 500000) g;
INSERT INTO message_mission (id, mission_id, auteur_id, contenu, cree_le)
SELECT 6000000 + g, 4000001 + (g % 100000), 1000001, 'Bonjour',
  now() - (g % 1000) * interval '1 minute'
FROM generate_series(1, 200000) g;
INSERT INTO journal_audit (id, acteur_id, action, cible, cible_id, cree_le)
SELECT 7000000 + g, 1000000 + (g % 50) + 1, 'DEMANDE_MASQUEE', 'DEMANDE', 1000000 + g,
  now() - (g % 365) * interval '1 day'
FROM generate_series(1, 300000) g;
ANALYZE;
