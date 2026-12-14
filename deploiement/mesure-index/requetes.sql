\pset pager off
\echo '### 1 demandes publiees pour un artisan (3 specialites)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM demande WHERE statut = 'PUBLIEE' AND specialite_id IN (1, 5, 9) AND masquee_le IS NULL ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 2 demandes du client'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM demande WHERE client_id = 1000042 ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 3 demandes ouvertes du client (quota)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT count(*) FROM demande WHERE client_id = 1000042 AND statut IN ('BROUILLON', 'PUBLIEE');
\echo '### 4 offres d une demande'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM offre WHERE demande_id = 1100000 ORDER BY cree_le, id;
\echo '### 5 offres de l artisan'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM offre WHERE artisan_id = 2000042 ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 6 offres en attente de l artisan (quota)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT count(*) FROM offre WHERE artisan_id = 2000042 AND statut = 'EN_ATTENTE';
\echo '### 7 offres echues (tache)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM offre WHERE statut = 'EN_ATTENTE' AND date_expiration <= now() ORDER BY date_expiration, id LIMIT 500;
\echo '### 8 missions d un client'
EXPLAIN (ANALYZE, COSTS OFF) SELECT m.* FROM mission m WHERE m.offre_id IN (SELECT o.id FROM offre o, demande d WHERE d.id = o.demande_id AND d.client_id = 1000042 UNION ALL SELECT o.id FROM offre o, profil_artisan p WHERE p.id = o.artisan_id AND p.utilisateur_id = 1000042) ORDER BY m.cree_le DESC, m.id DESC LIMIT 20;
\echo '### 9 missions d un artisan'
EXPLAIN (ANALYZE, COSTS OFF) SELECT m.* FROM mission m WHERE m.offre_id IN (SELECT o.id FROM offre o, demande d WHERE d.id = o.demande_id AND d.client_id = 2000042 UNION ALL SELECT o.id FROM offre o, profil_artisan p WHERE p.id = o.artisan_id AND p.utilisateur_id = 2000042) ORDER BY m.cree_le DESC, m.id DESC LIMIT 20;
\echo '### 10 notifications'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM notification WHERE utilisateur_id = 1000042 ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 11 notifications non lues (pastille, chaque minute)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT count(*) FROM notification WHERE utilisateur_id = 1000042 AND lue_le IS NULL;
\echo '### 12 messages d une mission'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM message_mission WHERE mission_id = 4000042 ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 13 journal d audit, page 1'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM journal_audit ORDER BY cree_le DESC, id DESC LIMIT 20;
\echo '### 14 demandes a expirer (tache)'
EXPLAIN (ANALYZE, COSTS OFF) SELECT id FROM demande WHERE statut = 'PUBLIEE' AND (date_intervention_souhaitee < now() OR modifie_le < now() - interval '60 days') ORDER BY id LIMIT 200;
\echo '### 15 moderation : demandes publiees, toutes specialites'
EXPLAIN (ANALYZE, COSTS OFF) SELECT * FROM demande WHERE statut = 'PUBLIEE' ORDER BY cree_le DESC, id DESC LIMIT 20;
