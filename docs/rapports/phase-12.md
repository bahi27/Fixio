# Rapport de la phase 12 : exploitation

Branche `phase-12` (depuis `phase-11`). Le travail est sur une seule branche de tâche,
`feature/ops-exploitation`, fusionnée en `--no-ff`.

## Fait

- **Tâches planifiées sûres à plusieurs instances.**
  - Verrou en base (V20, table `verrou_tache`) : un `INSERT … ON CONFLICT DO UPDATE …
    WHERE jusqua <= maintenant` atomique. Une seule instance gagne le bail, même sous 8
    essais simultanés (test).
  - Les 6 tâches passent par `ExecutionUnique`.
- **Expiration des demandes.** Une demande publiée dont la date souhaitée est passée, ou
  sans changement depuis 60 jours, devient ANNULEE. Ses offres en attente sont refusées,
  comme lors d'une annulation par le client. Le traitement se fait par lots, chaque
  demande dans sa transaction, et un conflit de version est ignoré.
- **Fichiers orphelins.** Les fichiers de plus de 24 h qu'aucune ligne ne référence sont
  supprimés chaque jour, pour les photos comme pour les documents des artisans.
- **Antivirus.**
  - Port `Antivirus`, adaptateur ClamAV (INSTREAM en TCP, sans bibliothèque), adaptateur
    inactif, faux adaptateur en test.
  - Chaque photo et chaque document est analysé avant d'être stocké. Fichier infecté :
    400, sans le nom du virus. clamd injoignable : 503.
  - Le démarrage refuse `clamav` sans hôte, ainsi que toute valeur inconnue.
- **Surveillance.**
  - `readiness` dépend de la base.
  - `/actuator/metrics` est réservé à l'ADMIN : 401 sans jeton, 403 pour un autre rôle.
  - Journaux JSON (ECS) avec `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`.
  - Alertes : `docs/surveillance.md`.
- **Index PostgreSQL** mesurés sur 200 000 demandes et 600 000 offres
  (`docs/index-postgresql.md`) :
  - index partiel V21 : 18,8 → 0,3 ms pour la liste des artisans ;
  - missions d'un utilisateur en `union all` : 9 → 0,2 ms.
- **Conteneurs.**
  - `Dockerfile` (distroless, `nonroot`) et `front/Dockerfile` (nginx sans root,
    uid 101).
  - Compose de développement avec ClamAV en option.
  - Compose de production d'exemple : Caddy, site, serveur, PostgreSQL, ClamAV.
- **Sauvegarde et restauration** (`deploiement/sauvegarde.sh`, `restauration.sh`) :
  - empreintes vérifiées avant restauration ;
  - confirmation explicite obligatoire ;
  - rotation locale.
- **Documentation** :
  - `docs/mise-en-production.md` réécrit : 13 étapes manuelles dans l'ordre, mise à jour,
    variables, tâches, plusieurs instances ;
  - README, PLAN.

## Vérifications

- Build complet `mvn -q clean verify` (JaCoCo 80/70, ArchUnit, Spotless) : EXIT=0,
  1176 tests, 0 échec.
- Front : lint et typecheck OK, Vitest 113/113.
- Playwright avec axe : 46/46, contre le jar en profil `dev` sur PostgreSQL 17, après
  application de V20 et V21. Les 6 baux des tâches étaient présents dans `verrou_tache`.
- **Images.**
  - Image serveur lancée **sans profil** (configuration de production) : santé `UP`,
    `/actuator/metrics` 401, Swagger 401, utilisateur 65532, volume de fichiers
    appartenant à 65532.
  - Image site en lecture seule : uid 101 ; pages du site → `index.html` ;
    `/assets` mis en cache un an.
- **Compose de production complet**, en local (domaine `localhost`, ports déplacés) :
  - HTTPS par Caddy, HTTP → HTTPS (308) ;
  - CSP et HSTS présents ;
  - API et site servis ; `/actuator/health` non transmis (le site répond à sa place) ;
  - aucun redémarrage.
- **Antivirus réel** (clamav/clamav:1.4) :
  - protocole vérifié : chaîne EICAR → `stream: Eicar-Test-Signature FOUND`, contenu
    sain → `stream: OK` ;
  - photo saine envoyée par Caddy → app → clamd : 201 ;
  - clamd arrêté : 503, rien n'est stocké.
- **Sauvegarde puis restauration** dans une base et un volume neufs : les 22 tables ont
  le même nombre de lignes, et l'empreinte de l'ensemble des fichiers est identique.
  Sans confirmation, le script refuse (code 2).

## Écarts

- **Une seule branche de tâche** pour les cinq tâches, comme en phases 10 et 11.
- **Préfixe `perf`** dans le commit c1f79aa (index V21 et requête des missions) : il
  n'est pas dans la liste de AGENTS.md. Il aurait fallu `refactor` ou `feat`. Ce n'est
  pas corrigé, faute d'avoir le droit de réécrire l'historique.
- **Case 1 de PLAN** cochée dans un commit séparé (2d5c43e), oubli répété de la phase 11.
  Les cases 2 à 5 sont cochées dans le commit qui termine leur tâche.
- **EICAR dans une image** : ClamAV ne reconnaît la chaîne de test qu'en début de
  fichier. Ajoutée à la fin d'un PNG valide, elle n'est pas signalée, et la photo est de
  toute façon reconstruite sans ces octets (75 octets stockés). La détection d'un
  fichier infecté est donc prouvée au niveau du protocole et par les tests avec un faux
  clamd, pas par un envoi de bout en bout.
- **Builds intermédiaires** sans les tests JPA, comme en phase 11. Ils ont tous tourné
  dans les builds de module `persistence` et dans le build complet.
- **Pas de notification** quand une demande expire : il faudrait un nouveau type, donc
  changer la contrainte de V18 et le site.
- **Déploiement sur un vrai serveur non fait** (case de la phase 5 laissée ouverte) :
  l'essai complet a tourné en local.

## Reste à faire (humain)

`docs/mise-en-production.md`, étapes 1 à 13 :

- hébergement, domaine, DNS ;
- SMTP ;
- secrets ;
- premier démarrage ;
- sauvegardes hors site chiffrées et essai de restauration ;
- alertes ;
- validation juridique ;
- paiement.
