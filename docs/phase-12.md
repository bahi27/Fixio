# Phase 12 : exploitation

Branche `phase-12`, depuis `phase-11`.

## Objectif

Rendre Fixio exploitable en production :

- images de conteneur ;
- tâches planifiées sûres à plusieurs instances ;
- antivirus des envois ;
- surveillance ;
- sauvegardes testées ;
- procédure de mise en production complète.

## Tâches

1. **Tâches planifiées.**
   - Verrou en base (migration V20, table `verrou_tache`). Chaque tâche prend un bail
     nommé avant de travailler. À plusieurs instances, une seule exécute la tâche par
     période.
   - Expiration des demandes anciennes : une demande PUBLIEE est annulée si sa date
     d'intervention souhaitée est passée, ou si elle n'a pas été modifiée depuis
     `BAHI27_DEMANDES_EXPIRATION` (60 jours par défaut). Ses offres en attente
     sont refusées, comme lors d'une annulation par le client. Le client la voit
     annulée dans sa liste. Il n'y a pas de notification : il faudrait un nouveau type,
     donc changer la contrainte de V18 et le site, ce qui est laissé pour plus tard.
   - Nettoyage des fichiers orphelins (photos et documents de vérification) : un fichier
     du stockage qu'aucune ligne ne référence, et plus vieux de 24 h, est supprimé.
2. **Antivirus.**
   - Port `Antivirus` (`domain/common`), demandé par la consigne.
   - Adaptateur ClamAV (protocole `INSTREAM` de `clamd` en TCP, sans bibliothèque).
   - Faux adaptateur dans les tests.
   - Chaque photo et chaque document de vérification est analysé avant d'être stocké.
3. **Surveillance.**
   - Journaux JSON (format ECS de Spring Boot) sur choix (`BAHI27_JOURNAUX_FORMAT`).
   - Santé (`/actuator/health`, base et disque compris).
   - Métriques Micrometer (`/actuator/metrics`) réservées au rôle ADMIN, jamais exposées
     par le reverse proxy.
   - Alertes documentées.
   - Mesure des index PostgreSQL sur les requêtes principales (EXPLAIN ANALYZE sur une
     base remplie), dans `docs/index-postgresql.md`.
4. **Conteneurs et sauvegardes.**
   - `Dockerfile` du serveur et `front/Dockerfile` : construction en plusieurs étapes,
     image finale minimale, utilisateur non root.
   - `docker-compose.yml` de développement, avec ClamAV en option.
   - `deploiement/docker-compose.prod.exemple.yml` : Caddy (HTTPS automatique), site,
     serveur, PostgreSQL et ClamAV.
   - Scripts `deploiement/sauvegarde.sh` et `deploiement/restauration.sh`, testés par un
     aller-retour réel.
5. **Documentation et fin de phase.**
   - `docs/mise-en-production.md` complet : étapes manuelles dans l'ordre.
   - Limiteur de débit à plusieurs instances, README, rapport.
   - Puis le rapport final `docs/rapports/final.md`.

## Décisions (option la plus simple et la plus sûre)

- **Verrou maison plutôt que ShedLock** : aucune dépendance ajoutée.
  - Une table et un `INSERT … ON CONFLICT DO UPDATE … WHERE jusqua < maintenant` : la
    base départage les instances.
  - Le bail n'est pas rendu en fin de tâche : il couvre la période. Une seconde instance
    ne relance donc pas la tâche juste après.
  - Le verrou est une classe de `persistence`, appelée par les tâches de `app`. Ce n'est
    pas une nouvelle interface du domaine.
- **Expiration** : la demande passe ANNULEE, statut déjà existant. Aucun nouveau statut,
  donc aucune contrainte modifiée.
- **Antivirus en mode `inactif` par défaut**, comme le paiement. Le mode `clamav` exige
  `BAHI27_CLAMAV_HOTE`. Le compose de production l'active.
  - Le port `Antivirus` est demandé explicitement par la consigne.
  - Un fichier infecté est refusé (400) et n'est jamais écrit sur le disque.
  - Un antivirus injoignable refuse l'envoi (503) : en cas de doute, on refuse.
- **Métriques sans nouvelle dépendance** : `/actuator/metrics` (Micrometer, déjà fourni
  par Actuator), protégé par le rôle ADMIN. Le format Prometheus demanderait
  `micrometer-registry-prometheus` (Apache 2.0) : c'est proposé dans le rapport, pas
  ajouté.
- **Journaux** : le format texte actuel reste le défaut, et ses tests restent valables.
  `BAHI27_JOURNAUX_FORMAT=ecs` active le JSON en production.
- **Images** :
  - serveur : `gcr.io/distroless/java21-debian12:nonroot` ;
  - site : `nginxinc/nginx-unprivileged:1.28-alpine` ;
  - construction : `maven:3.9-eclipse-temurin-21` et `node:24-alpine`.
  - Les quatre tags ont été vérifiés dans les registres le 2026-12-14.
- **Reverse proxy** : Caddy (`caddy:2-alpine`), qui obtient et renouvelle les
  certificats tout seul.
- **Limiteur de débit** : il reste en mémoire et compte par instance. La documentation
  dit comment faire à plusieurs instances : affinité par IP, limites divisées, ou une
  implémentation partagée du port `LimiteurDebit`, qui demandera une proposition.

## Critères de fin

- Build complet vert : JaCoCo 80/70, ArchUnit, Spotless.
- Lint, typecheck, Vitest, Playwright et axe verts.
- Les deux images se construisent et tournent sans root. Le serveur conteneurisé répond
  UP sur `/actuator/health`.
- Aller-retour sauvegarde → restauration réussi, avec comparaison des comptes de lignes.
- `docs/mise-en-production.md`, README, PLAN, `docs/rapports/phase-12.md` et
  `docs/rapports/final.md` à jour.
