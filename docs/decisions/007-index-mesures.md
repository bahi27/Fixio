# 007. Index PostgreSQL choisis après mesure

**Contexte.** Mesure du 2026-12-14 sur PostgreSQL 17 : 200 000 demandes, 600 000 offres, 100 000
missions. Deux lectures étaient lentes : les demandes d'un artisan (18,8 ms) et les missions (9 ms).

**Choix.** L'index partiel `idx_demande_publiees_recentes` (V21), dans l'ordre d'affichage : 0,3 ms.
La requête des missions en `union all` au lieu de `or`, pour passer par l'index unique : 0,2 ms.

**Écarté.** Un index par filtre d'administration : 11 ms suffisent pour une liste rare.

**Conséquences.** Avant d'ajouter un index, mesurer sur une copie, jamais sur la production :
`createdb mesure && pg_dump <base> | psql -d mesure`, puis `remplir.sql` et `requetes.sql` de
`deploiement/mesure-index/`. Le commentaire de V21 cite l'ancien nom de ce document.
