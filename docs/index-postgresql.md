# Mesure des index PostgreSQL

Mesure du 2026-12-14 sur PostgreSQL 17, dans un conteneur local.

## Méthode

1. Base jetable `mesure` : copie du schéma à jour (migrations 1 à 19, plus l'index de
   V21 créé à la main), remplie par `deploiement/mesure-index/remplir.sql`.
2. Volume :
   - 25 000 comptes, dont 5 000 artisans ;
   - 200 000 demandes, dont 40 000 publiées ;
   - 600 000 offres ;
   - 100 000 missions ;
   - 500 000 notifications ;
   - 200 000 messages ;
   - 300 000 lignes de journal d'audit.
3. `ANALYZE`, puis les requêtes de `deploiement/mesure-index/requetes.sql` en
   `EXPLAIN (ANALYZE)`. Ce sont celles que l'application envoie, réécrites en SQL.
4. Les temps sont mesurés à chaud, sur un poste de développement. Leur ordre de grandeur
   compte, pas leur valeur exacte.

Pour rejouer :

```sh
createdb mesure && pg_dump <base> | psql -d mesure
psql -d mesure -f deploiement/mesure-index/remplir.sql
psql -d mesure -f deploiement/mesure-index/requetes.sql
```

La mesure se fait sur une copie, **jamais sur la production**.

## Résultats

| # | Requête | Avant | Après | Plan après |
| --- | --- | --- | --- | --- |
| 1 | Demandes publiées vues par un artisan (3 métiers, page 1) | 18,8 ms | 0,3 ms | `idx_demande_publiees_recentes` (V21) |
| 2 | Demandes du client | 0,07 ms | 0,07 ms | `idx_demande_client` |
| 3 | Demandes ouvertes du client (quota) | 0,03 ms | 0,03 ms | `idx_demande_client` |
| 4 | Offres d'une demande | 0,04 ms | 0,02 ms | `uk_offre_demande_artisan` |
| 5 | Offres de l'artisan | 0,14 ms | 0,05 ms | `idx_offre_artisan` |
| 6 | Offres en attente de l'artisan (quota) | 0,6 ms | 0,2 ms | `idx_offre_artisan` |
| 7 | Offres échues (tâche, toutes les 10 min, lot de 500) | 25,6 ms | 12,0 ms | `idx_offre_expiration` |
| 8 | Missions d'un client | 9,1 ms | 0,2 ms | `uk_mission_offre`, requête réécrite |
| 9 | Missions d'un artisan | 8,8 ms | 0,5 ms | `uk_mission_offre`, requête réécrite |
| 10 | Notifications | 0,08 ms | 0,02 ms | `idx_notification_utilisateur` |
| 11 | Notifications non lues (pastille, chaque minute) | 0,02 ms | 0,02 ms | `idx_notification_non_lue` (partiel) |
| 12 | Messages d'une mission | 0,02 ms | 0,01 ms | `idx_message_mission` |
| 13 | Journal d'audit, page 1 | 0,05 ms | 0,05 ms | `idx_journal_audit_date` |
| 14 | Demandes à expirer (tâche, lot de 200) | 0,25 ms | 0,2 ms | clé primaire |
| 15 | Modération : demandes publiées, tous métiers | 20,6 ms | 11,0 ms | `idx_demande_publiees` puis tri |

Pour les requêtes non modifiées, les écarts entre « avant » et « après » viennent du
cache, pas d'un changement de plan.

## Changements faits

- **V21 `idx_demande_publiees_recentes`** : index partiel `(cree_le DESC, id DESC)` sur
  les demandes publiées et visibles.
  - Avant : l'index `(statut, specialite_id, cree_le)` trouvait les 7 000 demandes des
    trois métiers, puis PostgreSQL les triait toutes.
  - Après : l'index donne l'ordre d'affichage ; la lecture s'arrête après 20 demandes
    des bons métiers. La page 21 coûte environ 2 ms.
- **Missions d'un utilisateur** (`MissionSpringData.trouverParUtilisateur`) : les deux
  `in (…) or in (…)` deviennent une seule sous-requête `union all`.
  - Avant : la condition `or` empêchait l'index et faisait parcourir toute la table
    `mission`, ce qui grandit avec elle.
  - Après : la recherche passe par l'index unique `uk_mission_offre`.
  - Le comportement est inchangé : les tests de pagination de `MissionRepositoryJpaTest`
    passent.

## À surveiller

- **#15, modération** : une liste d'administration, rare, à 11 ms pour 40 000 demandes
  publiées. Rien à faire tant que ce volume n'est pas décuplé.
- **#7, offres échues** : tâche de fond toutes les 10 minutes, 12 ms pour un lot de 500.
  Ce temps n'est pas vu par les utilisateurs.
- **Un métier très rare** (moins de 1 % des demandes publiées) peut faire parcourir
  longtemps le nouvel index de la requête #1. Le planificateur revient alors à
  `idx_demande_publiees` grâce aux statistiques.
- **En production**, activer `pg_stat_statements` et relever chaque mois les requêtes les
  plus coûteuses (`docs/mise-en-production.md`, surveillance).
