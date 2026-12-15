# Surveillance de Mainforte

## Journaux

- Par défaut, une ligne de texte par événement : date ISO 8601, fil, niveau, classe,
  message.
- **En production, choisir le JSON** avec `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`. Le
  format est Elastic Common Schema, intégré à Spring Boot, sans dépendance. Chaque ligne
  est un objet JSON : `@timestamp`, `log.level`, `log.logger`, `message`, `process`,
  `service.version`. Vérifié le 2026-12-14 sur le jar en lancement réel.
- Les journaux partent sur la sortie standard. L'hébergeur ou Docker les collecte
  (`docker compose logs`, ou un pilote de journalisation vers la plateforme choisie).
- Ce qui n'y figure jamais :
  - mots de passe, adresse e-mail complète et jetons, vérifiés par
    `JournauxSansDonneesSensiblesTest` ;
  - motifs libres, journalisés « motif fourni » depuis la phase 8.

## Santé

| Adresse | Accès | Sens |
| --- | --- | --- |
| `/actuator/health` | public, sans détail | `UP` si l'application et la base répondent |
| `/actuator/health/liveness` | public | le processus tourne : sinon, redémarrer le conteneur |
| `/actuator/health/readiness` | public | prête à recevoir du trafic (la base répond) : sinon, ne plus lui envoyer de requêtes |

L'image Docker du serveur ne contient pas `curl` (image distroless). La sonde de santé
se fait donc depuis l'extérieur du conteneur : reverse proxy, orchestrateur, ou service
de surveillance via le domaine public si le reverse proxy expose `/actuator/health`.
L'exemple Caddy ne le fait pas.

## Métriques

- `/actuator/metrics` et `/actuator/metrics/{nom}` (Micrometer, JSON) sont **réservés au
  rôle ADMIN**. Sans jeton, la réponse est 401 ; avec un autre rôle, 403.
- Le reverse proxy ne transmet que `/api/*` : les métriques ne sont jamais publiques. On
  les lit depuis le réseau privé, avec le jeton d'un administrateur.
- Métriques utiles :
  - `http.server.requests` (par `uri`, `status`, `outcome`) ;
  - `jvm.memory.used` ;
  - `hikaricp.connections.active` et `hikaricp.connections.pending` ;
  - `process.cpu.usage` ;
  - `disk.free` (par la santé).
- **Proposition non appliquée** : pour Prometheus, ajouter
  `io.micrometer:micrometer-registry-prometheus` (Apache 2.0, version gérée par Spring
  Boot) au module `app`, puis exposer `prometheus` avec la même règle ADMIN, ou sur un
  port de gestion privé.

## Alertes à mettre en place

| Alerte | Condition | Gravité | Réaction |
| --- | --- | --- | --- |
| Site injoignable | `/actuator/health` ≠ 200 pendant 2 minutes | critique | journaux du serveur, base, disque |
| Base indisponible | `/actuator/health/readiness` ≠ 200 | critique | état de PostgreSQL, connexions |
| Erreurs serveur | plus de 1 % de réponses 5xx sur 5 minutes (`http.server.requests`, `outcome=SERVER_ERROR`) | haute | journaux `ERROR` de `GlobalExceptionHandler` |
| Paiement en panne | journaux « Prestataire de paiement indisponible » répétés | haute | statut de Stripe, clés |
| Remboursement à relancer | journal « Remboursement du paiement … a relancer » | haute | relancer depuis Administration → Paiements |
| Versement en échec | journal « Versement … a relancer » plus de 4 fois en une heure, ou versement à 20 tentatives | haute | Administration → Versements : dernière erreur, puis « Relancer » |
| Antivirus en panne | journaux « Analyse antivirus impossible » | haute | conteneur `clamav`, mise à jour des signatures |
| Disque | moins de 15 % libre sur le volume des fichiers ou de la base | haute | purge, agrandissement |
| Pool de connexions saturé | `hikaricp.connections.pending` > 0 pendant 5 minutes | moyenne | requêtes lentes (`pg_stat_statements`) |
| Abus | rafales de journaux « Limite de debit … atteinte » | moyenne | adresse IP, blocage au reverse proxy |
| Sauvegarde | aucune sauvegarde de moins de 26 h | critique | `deploiement/sauvegarde.sh`, espace disque |
| Certificat | expiration dans moins de 14 jours | haute | renouvellement de Caddy, DNS |

Le choix de l'outil (service de supervision externe, Grafana, alertes de l'hébergeur)
est une décision humaine : voir `docs/mise-en-production.md`.

## Base de données

- Activer `pg_stat_statements` et relever chaque mois les requêtes les plus coûteuses.
  Référence : `docs/index-postgresql.md`.
- Les tâches planifiées prennent un bail dans `verrou_tache`. La colonne `instance`
  indique quelle instance a travaillé, et `jusqua` quand une autre pourra prendre la
  suite.
