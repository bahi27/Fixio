# Mainforte

Plateforme de mise en relation entre clients et artisans : un client publie une
demande, les artisans proposent des offres, le client en accepte une et une
mission est créée.

Modules en place : `user` (comptes, adresses, jetons), `catalog` (catégories,
spécialités, profils artisans vérifiés), `request` (demandes, photos jointes,
offres) et `mission` (créée à l'acceptation d'une offre, puis planifiée,
démarrée, terminée ou annulée).

## Prérequis

- **JDK 21 Eclipse Temurin** (`java -version` doit afficher Temurin 21 ; ne pas
  utiliser un JDK Oracle)
- **Maven 3.9 ou plus**
- **Node.js 24**, pour le site web seulement
- **Docker** avec le plugin **Compose** (utilisé pour PostgreSQL et pour les
  tests d'intégration Testcontainers)

## Démarrage rapide

```bash
git clone <url-du-depot> bahi27
cd bahi27
./run.sh
```

Le script copie `.env.example` en `.env` si nécessaire, démarre PostgreSQL,
attend qu'il soit prêt, construit le projet **sans les tests**, puis lance le
module `app`. Sous Windows, utiliser `run.bat` (terminal `cmd`).

Une fois démarré :

| Adresse | Contenu |
| --- | --- |
| http://localhost:8080/actuator/health | état de l'application (`{"status":"UP"}`) |
| http://localhost:8080/swagger-ui.html | interface Swagger UI (profil `dev`, sans jeton) |
| http://localhost:8080/v3/api-docs | description OpenAPI (titre `Mainforte API`, version du projet) |

Pour arrêter l'application : `Ctrl+C`. Pour arrêter la base :
`docker compose down` (les données restent dans le volume `pgdata`).

## Documentation interactive (Swagger UI)

L'adresse à ouvrir est **http://localhost:8080/swagger-ui.html**.
`./run.sh` et `run.bat` lancent l'application avec le profil `dev`, dans lequel
Swagger et `/v3/api-docs` (ainsi que toutes les ressources chargées par la page)
sont accessibles **sans jeton**. Hors `dev`, ces routes ne sont pas publiques et
le profil `prod` désactive complètement springdoc (réponse 401 ou 404).

Pour appeler une route protégée depuis Swagger :

1. exécuter `POST /api/auth/connexion` avec un email et un mot de passe ;
2. copier la valeur du champ `jeton` de la réponse ;
3. cliquer sur le bouton **Authorize**, coller **le jeton seul** (sans `Bearer`)
   et valider.

Swagger ajoute lui-même l'en-tête `Authorization: Bearer <jeton>`. Le jeton est
opaque (32 octets en Base64 URL, ce n'est pas un JWT) et vaut 24 heures ; la
déconnexion (`POST /api/auth/deconnexion`) le révoque.

## Le site web

Le site est dans `front/` (React, TypeScript, Vite). Il faut **Node.js 24** et le
serveur lancé par `./run.sh`.

```bash
cd front
npm ci           # la première fois, puis quand package-lock.json change
npm run dev      # http://localhost:5173
```

Vite transmet `/api` au serveur : pour le navigateur, tout vient de la même
adresse. Si le serveur n'est pas sur `http://localhost:8080`, indiquer son
adresse dans la variable `BAHI27_API`.

| Dossier | Contenu |
| --- | --- |
| `src/api` | seul endroit qui appelle l'API ; formes des réponses vérifiées par zod |
| `src/auth` | session en cours et accès par rôle |
| `src/pages` | une page par fichier |
| `src/composants` | champs, boutons, listes, confirmations |
| `src/styles` | `tokens.css` (couleurs, tailles, ombres) : toute valeur de style en vient ; un fichier par partie (`base`, `formulaires`, `cartes`, `entete`, `pages`) |
| `captures` | captures d'écran de chaque page (`npm run captures`, voir `docs/captures`) |
| `src/textes.ts` | tous les textes affichés |

La session est un cookie `HttpOnly` : aucun script ne peut le lire, et rien n'est
gardé dans le stockage du navigateur. Chaque modification envoie en plus un jeton
CSRF (`GET /api/csrf`).

```bash
npm run lint && npm run typecheck && npm test   # contrôles rapides, sans serveur
npm run build                                   # site construit dans front/dist
```

### Tester le site

Les parcours Playwright utilisent le vrai serveur et sa base. Ils ont besoin d'un
compte ADMIN : définir `BAHI27_ADMIN_EMAIL` et `BAHI27_ADMIN_MOT_DE_PASSE` pour le
serveur **et** dans le terminal des tests. Lancer aussi le serveur avec
`BAHI27_ANNUAIRE_ACTIF=false` : les tests n'interrogent jamais l'Annuaire des
entreprises (le parcours attend « Non contrôlé »). Ils créent des comptes et des demandes
d'essai : à lancer sur une base de développement.

```bash
npx playwright install chromium   # la première fois
npm run e2e                       # parcours complets, accessibilité comprise (axe)
```

Le port 5173 doit être libre : arrêter `npm run dev` avant.

## Commandes utiles

```bash
mvn clean verify                        # build complet + tous les tests + formatage
mvn -pl app spring-boot:run -Dspring-boot.run.profiles=dev   # lancer l'application (Swagger ouvert)
mvn -DskipTests install                 # construire sans les tests
docker compose up -d --wait             # démarrer PostgreSQL et attendre qu'il soit prêt
docker compose down                     # arrêter PostgreSQL
docker compose --profile antivirus up -d                  # PostgreSQL et ClamAV (facultatif)
docker build -t bahi27-serveur . && docker build -t bahi27-site front   # images de production
```

`mvn clean verify` exige Docker : les tests d'intégration démarrent un
PostgreSQL jetable avec Testcontainers.

## Configuration

Toute la configuration passe par des variables d'environnement. Le profil `dev`
(celui de `./run.sh`) fournit des valeurs par défaut ; **sans profil ou en `prod`,
aucune variable n'a de défaut** et l'application refuse de démarrer en nommant
celles qui manquent (liste complète : `docs/configuration.md`).

| Variable | Défaut en `dev` | Rôle |
| --- | --- | --- |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME` | `localhost`, `5432`, `bahi27` | base de développement (en production : `DATABASE_URL`) |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | `bahi27` | compte PostgreSQL |
| `BAHI27_ORIGINES_AUTORISEES` | `http://localhost:5173,http://localhost:8080` | origines web autorisées |
| `BAHI27_ADMIN_EMAIL`, `BAHI27_ADMIN_MOT_DE_PASSE` | vides (aucun ADMIN créé) | premier compte ADMIN |
| `BAHI27_STOCKAGE_DOSSIER` | `donnees/pieces-jointes` | dossier des photos jointes aux demandes (jamais servi directement ; ignoré par Git) |
| `BAHI27_COURRIEL_MODE` | `journal` | en `dev`, les e-mails (liens de confirmation, mot de passe oublié) sont écrits dans les logs au lieu d'être envoyés ; en production `smtp` avec `BAHI27_SMTP_*` |
| `BAHI27_ANTIVIRUS_MODE` | `inactif` | `clamav` avec `docker compose --profile antivirus up -d` (clamd sur `localhost:3310`) |
| `BAHI27_PAIEMENT_MODE` | `simulation` | en `dev`, le paiement d'une mission est accepté sans prestataire ; en production `inactif` (défaut) ou `stripe` avec `BAHI27_STRIPE_*` (voir `docs/paiement.md`) |
| `BAHI27_COMMISSION_POURCENTAGE` | `10` | part gardée par la plateforme sur chaque versement à l'artisan, entier de 0 à 99 |

`docker-compose.yml` lit le fichier `.env` (créé à partir de `.env.example`).
Aucun secret n'est stocké dans le dépôt : `.env` est ignoré par Git.

## Structure du projet

Projet Maven multi-modules, architecture hexagonale, packages
`fr.bahi27.<couche>.<domaine>` :

| Module | Contenu |
| --- | --- |
| `domain` | règles métier, **aucune dépendance de production** (ni Spring, ni JPA) ; JUnit uniquement en scope `test` |
| `application` | orchestration des cas d'usage |
| `persistence` | base de données, migrations Flyway, adaptateurs |
| `security` | hachage BCrypt des mots de passe et jetons opaques |
| `storage` | stockage des fichiers sur disque local, sous une clé UUID |
| `web` | API HTTP, gestion d'erreurs commune |
| `app` | point d'entrée Spring Boot, configuration, tâches planifiées, tests d'intégration |

Les frontières sont vérifiées automatiquement par un test ArchUnit
(`app/src/test/java/fr/bahi27/app/ArchitectureTest.java`) : le build échoue si
`domain` importe Spring/JPA, si `web` touche `persistence`, si `application`
touche les adaptateurs, si un domaine dépend d'un autre domaine,
ou si `request` dépend de `mission`.

La couverture est mesurée par JaCoCo ; `mvn verify` échoue si un module de
production descend sous **80 % des lignes** ou **70 % des branches**. Le
rapport global est écrit dans `app/target/site/jacoco-aggregate/index.html`.

## Git

Les règles Git sont dans `AGENTS.md` : une branche par tâche, plusieurs petits
commits en français au format `<préfixe>(<domaine>): <description>`, fusion en
`--no-ff`, jamais de réécriture d'historique. Aucun commit ne laisse le build rouge.

## Parcours d'une demande (module `request`)

| Rôle | Route | Effet |
| --- | --- | --- |
| CLIENT | `POST /api/clients/moi/demandes` | crée une demande en BROUILLON (ville et code postal copiés de son adresse) |
| CLIENT | `POST /api/clients/moi/demandes/{id}/pieces-jointes` | joint une image JPEG, PNG ou WebP (contenu vérifié, 5 Mo, 5 fichiers) |
| CLIENT | `POST /api/clients/moi/demandes/{id}/publication` | publie la demande |
| ARTISAN vérifié | `GET /api/artisans/moi/demandes` | liste les demandes publiées de ses spécialités, sans donnée du client |
| ARTISAN vérifié | `POST /api/artisans/moi/demandes/{id}/offres` | propose une offre (une seule par demande) |
| CLIENT | `GET /api/clients/moi/demandes/{id}/offres` | lit les offres reçues (champs publics de l'artisan) |
| CLIENT | `POST /api/clients/moi/demandes/{id}/offres/{offreId}/acceptation` | accepte une offre : les autres sont refusées, la demande est attribuée, la mission est créée |

Une ressource d'un autre utilisateur répond 404, un mauvais rôle 403. Les
offres en attente expirent automatiquement (tâche planifiée, délai
`bahi27.offres.expiration-delai-ms`, 10 minutes par défaut).

## Parcours d'une mission (module `mission`)

PLANIFIEE → EN_COURS → TERMINEE ; ANNULEE depuis PLANIFIEE ou EN_COURS.

| Rôle | Route | Effet |
| --- | --- | --- |
| CLIENT | `GET /api/clients/moi/missions` et `/{id}` | ses missions (paginées) et le détail de l'une d'elles |
| CLIENT | `POST /api/clients/moi/missions/{id}/annulation` | annule avant le démarrage ; la demande passe ANNULEE |
| ARTISAN | `GET /api/artisans/moi/missions` et `/{id}` | ses missions (paginées) et le détail de l'une d'elles |
| ARTISAN | `PUT /api/artisans/moi/missions/{id}/planification` | fixe ou déplace la date d'intervention |
| ARTISAN | `POST /api/artisans/moi/missions/{id}/demarrage` | démarre (une date doit être fixée) |
| ARTISAN | `POST /api/artisans/moi/missions/{id}/fin` | termine ; la demande passe TERMINEE |
| ARTISAN | `POST /api/artisans/moi/missions/{id}/annulation` | annule, même en cours ; la demande passe ANNULEE |

Le détail montre l'adresse complète et le téléphone de l'autre participant
seulement tant que la mission est PLANIFIEE ou EN_COURS.

## Avis, messagerie et notifications (phase 10)

| Rôle | Route | Effet |
| --- | --- | --- |
| CLIENT | `GET`, `POST /api/clients/moi/missions/{id}/avis` | lire son avis ; noter l'artisan de 1 à 5 après une mission TERMINEE, une seule fois |
| ARTISAN | `GET /api/artisans/moi/avis` | avis visibles reçus, sans rien sur le client |
| CLIENT, ARTISAN | `GET`, `POST /api/{clients,artisans}/moi/missions/{id}/messages` | conversation de la mission ; écriture pendant PLANIFIEE et EN_COURS ; tout e-mail ou numéro de téléphone est refusé (400) |
| CLIENT, ARTISAN | `POST …/messages/{messageId}/signalement` | signaler un message de l'autre participant |
| CLIENT, ARTISAN | `/api/utilisateurs/moi/notifications` (`GET`, `/non-lues`, `/{id}/lue`, `/lues`) | notifications du site |
| CLIENT, ARTISAN | `GET`, `PUT /api/utilisateurs/moi/preferences-notification` | e-mails acceptés : offres, messages, missions |
| ADMIN | `/api/admin/avis` et `/{id}/masquer` | masquer un avis : il sort de la note de l'artisan (journalisé) |
| ADMIN | `/api/admin/messages/signales`, `/{id}/masquer`, `/{id}/classer` | modérer les messages signalés (journalisé) |

Les offres reçues montrent la note moyenne et le nombre d'avis de l'artisan. Un e-mail
part seulement vers une adresse confirmée, pour une catégorie acceptée, et un seul tant
qu'un message de la mission reste non lu.

## Paiement et versement aux artisans (phases 11 et 13)

| Rôle | Route | Effet |
| --- | --- | --- |
| CLIENT | `GET`, `POST /api/clients/moi/missions/{id}/paiement` | lire l'état ; payer une mission PLANIFIEE ou EN_COURS (renvoie l'adresse de la page de paiement Stripe) |
| CLIENT | `POST /api/clients/moi/missions/{id}/paiement/fin` | confirmer la fin d'une mission TERMINEE : le paiement est libéré et le versement à l'artisan part, commission déduite (refusé en litige) |
| ARTISAN | `GET /api/artisans/moi/missions/{id}/paiement`, `GET /api/artisans/moi/paiements` | état du paiement de ses missions |
| ARTISAN | `GET`, `POST /api/artisans/moi/compte-versement`, `POST …/actualisation` | état de son compte Stripe Express ; l'ouvrir ou continuer l'inscription (profil vérifié, sinon 403) ; relire l'état |
| ARTISAN | `GET /api/artisans/moi/versements` | ses versements : brut, commission, net, statut |
| ADMIN | `GET /api/admin/versements?statut`, `POST /{id}/relance`, `POST /{id}/annulation` | versements ; relancer ou annuler (journalisé) |
| ADMIN | `GET /api/admin/comptes-versement?etat` | comptes de versement des artisans |
| ADMIN | `GET /api/admin/paiements?statut&litige`, `POST /{id}/liberation`, `POST /{id}/remboursement` | paiements et litiges ; libérer ou rembourser (journalisé) |
| Public | `POST /api/paiements/webhook` | événements Stripe, authentifiés par leur signature (400 sinon), idempotents |

Quand le paiement en ligne est actif, l'artisan ne peut pas commencer l'intervention
avant le paiement (400), et une annulation rembourse le client. Sans compte de versement
actif, l'argent de l'artisan attend. Aucune donnée de carte ni de compte
bancaire ne passe par Mainforte. Ce que l'humain doit faire (compte Stripe, mode live, validation
juridique) : `docs/paiement.md`.

## Exploitation (phase 12)

- **Images** :
  - `Dockerfile` : serveur, image distroless, utilisateur non root ;
  - `front/Dockerfile` : site, nginx sans root.
- **Production** : `deploiement/docker-compose.prod.exemple.yml`, avec Caddy (HTTPS
  automatique), PostgreSQL et ClamAV. Procédure : `docs/mise-en-production.md`.
- **Tâches planifiées** : un bail en base (`verrou_tache`) garantit une seule exécution
  par période, même à plusieurs instances. Elles couvrent :
  - l'expiration des offres et des demandes périmées ;
  - les fichiers orphelins ;
  - les jetons ;
  - les documents des artisans ;
  - les adresses IP du journal.
- **Antivirus** : `BAHI27_ANTIVIRUS_MODE=clamav` analyse chaque photo et chaque document
  avant stockage. Fichier infecté : 400 ; clamd injoignable : 503.
- **Surveillance** :
  - `/actuator/health`, avec `liveness` et `readiness` ;
  - `/actuator/metrics`, réservé à l'ADMIN ;
  - journaux JSON avec `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`.
  - Alertes : `docs/surveillance.md`.
- **Sauvegardes** : `deploiement/sauvegarde.sh` et `deploiement/restauration.sh`. Un
  aller-retour a été testé : 22 tables et fichiers identiques.

## Limites

| Règle | Valeur | Réponse |
| --- | --- | --- |
| Connexion | 5 essais par minute et par adresse IP | 429 |
| Inscription | 5 par heure et par adresse IP | 429 |
| E-mails (mot de passe oublié, réinitialisation, confirmation d'adresse, renvoi) | 5 par heure et par adresse IP, toutes ces routes ensemble | 429 |
| Messages de mission | 30 par heure et par compte | 429 |
| Reste de l'API | 120 requêtes par minute et par utilisateur (par adresse IP sans jeton) | 429 |
| Demandes ouvertes (brouillon ou publiée) | 20 par client | 429 |
| Offres en attente | 50 par artisan | 429 |
| Photos | 5 par demande, 5 Mo et 25 millions de pixels chacune | 400 ou 413 |

Un 429 porte l'en-tête `Retry-After`, en secondes. Les photos sont reconstruites
à l'arrivée : position GPS et autres métadonnées ne sont jamais stockées.

## Erreurs et logs

Toutes les erreurs HTTP renvoient le même format JSON (`status`, `error`,
`message`, `path`, et `validationErrors` le cas échéant). Aucun détail
technique n'est exposé au client : la trace complète part dans les logs.
Les logs sont horodatés en ISO-8601 et n'exposent ni mot de passe ni secret ;
seul `health` est exposé sous `/actuator`.

## Documentation

- `AGENTS.md` : règles de code et de collaboration (fait foi)
- `PLAN.md` : feuille de route par phases et journal des décisions
- `docs/mise-en-production.md` : étapes manuelles de mise en production dans l'ordre, sauvegardes, plusieurs instances
- `docs/configuration.md` : toutes les variables d'environnement
- `docs/decisions/` : décisions d'architecture et leurs raisons
- `docs/surveillance.md` : journaux, santé, métriques, alertes à mettre en place
- `docs/index-postgresql.md` : mesure des index sur un gros volume
- `deploiement/` : compose de production (Caddy, site, serveur, PostgreSQL, ClamAV), scripts de sauvegarde et de restauration
- `docs/paiement.md` : trajet de l'argent, états, cas d'erreur, étapes manuelles (Stripe Connect, mode live, validation juridique)
- `docs/partie-1.puml` : modèle de données de référence
- `docs/vision-complete.puml` : vue d'ensemble du projet (pas un support de code)
