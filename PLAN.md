# PLAN.md : stratégie et feuille de route

Ce fichier dit **quoi construire et dans quel ordre**.
Les règles de code sont dans `AGENTS.md`. Le modèle de données est dans
`docs/partie-1.puml`. En cas de doute, ces deux fichiers font foi.

## Objectif

Plateforme de mise en relation entre clients et artisans.
Un client publie une demande, des artisans proposent des offres,
le client en accepte une, une mission est créée.

Périmètre du MVP : modules `user`, `catalog`, `request`, `mission`.
Tout le reste est hors périmètre tant que le MVP n'est pas validé.

## Règles de fonctionnement

1. Une phase à la fois. Ne commence jamais la phase suivante sans que
   je l'aie validée.
2. Une tâche à la fois, dans l'ordre de la liste.
3. Quand une tâche est terminée, coche-la ici (`[x]`) dans le même commit.
4. Si une tâche est floue ou demande un choix technique, pose la question
   avant de coder.
5. Ne modifie pas le modèle de données sans me le proposer d'abord.

## Cycle à appliquer pour chaque tâche

1. **Comprendre** : relis la tâche, le diagramme et le code existant concerné.
2. **Annoncer** : explique en 3 à 5 lignes ce que tu vas faire.
3. **Écrire les tests** : décris le comportement attendu en tests d'abord.
4. **Coder** : le minimum pour faire passer les tests.
5. **Vérifier** : lance `mvn verify`. Tout doit être vert.
6. **Résumer** : en langage simple, ce qui a changé, les fichiers touchés,
   ce que je dois vérifier.
7. **Commit** : un commit par tâche, message clair en français.

## Définition de "terminé"

Une tâche est terminée seulement si :

- [ ] `mvn verify` passe sans erreur ni avertissement nouveau
- [ ] le code est formaté automatiquement
- [ ] les services ont des tests unitaires, les endpoints un test d'intégration
- [ ] les entrées utilisateur sont validées
- [ ] aucune dépendance n'a été ajoutée sans mon accord
- [ ] le résumé est écrit et compréhensible sans lire le code

## Phase 0 : fondations

But : un projet vide qui démarre, se teste et se déploie.

**État : terminé le 2026-11-19** — 15 tâches, build vert (29 tests), `./run.sh`
validé sur un clone propre.

- [x] Projet parent Maven + modules vides : domain, application, persistence,
      web, app. Les dépendances entre modules sont celles d'AGENTS.md.
      `mvn clean verify` passe. `domain` n'a aucune dépendance.
- [x] Projet Spring Boot (Java 21, Maven), structure par modules métier
- [x] `docker-compose.yml` avec PostgreSQL pour le développement
- [x] Flyway configuré, première migration vide
- [x] Configuration par variables d'environnement (aucun secret dans le code)
- [x] Formatage automatique et `mvn verify` qui l'applique
- [x] Un test d'intégration avec Testcontainers qui démarre l'application
- [x] Endpoint de santé (`/actuator/health`)
- [x] OpenAPI (Swagger UI) accessible en local
- [x] Gestion d'erreurs globale : format JSON unique, jamais d'erreur technique visible
- [x] Logs structurés
- [x] Intégration continue (GitHub Actions) qui lance `mvn verify`
- [x] `README.md` : comment lancer le projet en 3 commandes
- [x] Test d'architecture automatique (ArchUnit `archunit-junit5` 1.5.1, Apache 2.0) qui
      fait échouer `mvn verify` si :
      - `domain` importe Spring, JPA ou Jackson
      - `web` accède à `persistence`
      - `application` accède à `persistence` ou `web`
      - un domaine (`fr.bahi27.domain.<domaine>`) dépend d'un autre domaine
      - un controller utilise directement un Repository
- [x] Seuil JaCoCo : 70 % des lignes et 60 % des branches, appliqué par module de
      production dans `mvn verify` (le goal `check` n'analyse que les classes du
      module courant) ; rapport agrégé conservé pour la vue d'ensemble
**Validation attendue :** je clone le projet, je lance 3 commandes, ça marche.

## Phase 1 : module `user`

- [x] Migration : tables `utilisateur` et `adresse` (V2, email unique, index, clés étrangères)
- [x] Inscription (email unique, mot de passe haché, rôle CLIENT ou ARTISAN)
- [x] Connexion avec jeton (proposer l'approche avant de coder, application stateless)
- [x] Connexion : même message et même travail de hachage, que l'email existe ou non
- [x] Sécurité portée par Spring Security : refus par défaut, liste blanche explicite, jeton opaque
- [x] Un utilisateur ne peut jamais s'attribuer le rôle ADMIN lui-même
- [x] Premier compte ADMIN créé au démarrage depuis les variables d'environnement (aucun ADMIN si absentes)
- [x] Consulter et modifier son profil
- [x] Gérer ses adresses (une seule adresse par défaut)
- [x] Désactiver son compte
- [x] Déconnexion : le jeton courant est révoqué, les autres sessions restent ouvertes
- [x] Changement de mot de passe (ancien mot de passe exigé, tous les jetons révoqués)
- [x] Nettoyage planifié des jetons expirés
- [x] Contrôle d'accès : chaque endpoint indique quel rôle y a droit
- [x] Tests : cas normaux et cas d'erreur (email déjà pris, mot de passe faible, accès refusé)
- [x] Journaux sans donnée sensible : ni jeton, ni mot de passe, ni email complet
- [x] Tests de sécurité sur toutes les routes protégées : sans jeton (401), mauvais rôle (403),
      jeton d'un autre utilisateur, jeton expiré, jeton révoqué, compte désactivé
- [x] Swagger : chaque endpoint documenté (résumé et codes de retour)
- [x] Seuil JaCoCo relevé à 80 % des lignes et 70 % des branches, par module

## Phase 2 : module `catalog`

- [x] Domaine : catégories, spécialités, profil artisan (SIRET contrôlé par la clé de Luhn,
      transitions de vérification, ville d'intervention normalisée) avec leurs règles testées
- [x] Migration : catégories, spécialités, profil artisan, spécialités de l'artisan
- [x] Lister catégories et spécialités (lecture publique, paginée)
- [x] Créer et modifier catégories et spécialités (ADMIN uniquement)
- [x] Création du profil artisan (SIRET unique, statut EN_ATTENTE)
- [x] L'artisan gère ses spécialités, tarif indicatif et années d'expérience
- [x] Vérification d'un artisan par un ADMIN (VERIFIE ou REFUSE)
- [x] Recherche d'artisans par spécialité et ville (paginée, avec index)
- [x] Données de départ : quelques catégories et spécialités via migration
- [x] Seuils JaCoCo vérifiés module par module (80 % des lignes, 70 % des branches)
- [x] Lancement réel avec `./run.sh` : Swagger en profil `dev` et scénario complet
      (inscription artisan, création du profil, vérification par ADMIN, recherche)

## Phase 3 : module `request`

Spécification détaillée : `docs/phase-3.md` (règles, rôles, visibilité).

Étape A : métier
- [x] 1. `domain` : Demande, PieceJointe, Offre, NiveauUrgence, StatutDemande, StatutOffre,
      interfaces DemandeRepository, OffreRepository, PieceJointeRepository, FileStorage,
      règles dans les classes et tests unitaires de chaque règle

Étape B : décisions de conception (arrêt obligatoire)
- [x] 2. Adresse de la demande, unicité de l'offre ACCEPTEE en concurrence, point d'extension
      pour la mission (phase 4), demandes vues par l'artisan via `catalog` : validées par
      le propriétaire

Étape C
- [x] 3. `persistence` : migrations, entités JPA, mappers, Repository, un test
      Testcontainers par repository (aller-retour, unicité, contraintes, pagination)
- [x] 4. Module `storage` : FileStorage sur disque local (chemin interdit, nom hostile,
      fichier absent)
- [x] 5. Client : créer une demande en BROUILLON, la modifier, la publier, l'annuler,
      lister les siennes (paginé), voir le détail d'une des siennes
- [x] 6. Pièces jointes : ajouter, lister, télécharger, supprimer (JPEG, PNG, WebP
      vérifiés par leur contenu, 5 Mo, 5 fichiers par demande)
- [x] 7. Point d'étape (arrêt obligatoire) : rapport fait le 2026-12-01, reprendre à la tâche 8
      après le « continue » du propriétaire

Étape D
- [x] 8. Artisan VERIFIE : demandes PUBLIEE de ses spécialités (paginé, sans donnée
      personnelle du client)
  - [x] Habilitation de l'artisan lue dans `catalog` (`consulterHabilitation`) et règle
        `AccesArtisan` (faites en avance, tâche 6)
- [x] 9. Artisan : proposer, modifier, retirer une offre ; voir ses offres
- [x] 10. Client : consulter les offres reçues (champs publics de l'artisan)
- [x] 11. Client : accepter une offre (une transaction, les autres REFUSEE, demande
      ATTRIBUEE, test de concurrence) ; annuler une demande PUBLIEE (offres EN_ATTENTE
      vers REFUSEE)
  - [x] Annulation d'une demande PUBLIEE avec refus des offres EN_ATTENTE (faite en avance,
        tâche 5 ; test HTTP avec de vraies offres ajouté en tâche 11)
  - [x] Verrouillage optimiste et test déterministe du conflit (fait en avance, tâche 3)
- [x] 12. Expiration des offres par tâche planifiée

Étape E : fin de phase
- [x] 13. Seuils JaCoCo par module (80 % des lignes, 70 % des branches)
- [x] 14. PLAN.md, Journal des décisions, AGENTS.md et README à jour ; ajouts en phase 5
- [x] 15. Lancement réel avec `./run.sh` et scénario complet (client, deux artisans,
      demande avec photo, deux offres, acceptation, non-fuite)

## Phase 4 : module `mission`

Hors périmètre : payment, review, messaging, notification, dispute (pas de LITIGE,
pas de paiement, pas d'avis). `mission` dépend de `request`, jamais l'inverse.

- [x] 1. `domain` : Mission, StatutMission, MissionRepository (PageRequete, PageResultat),
      transitions PLANIFIEE -> EN_COURS -> TERMINEE, PLANIFIEE ou EN_COURS -> ANNULEE ;
      tests de chaque transition autorisée et interdite
- [x] 2. Étape B (arrêt) : qui fait quoi, effet d'une annulation, adresse supprimée
      (copie dans la mission), coordonnées révélées, changement de service de la route
      d'acceptation
- [x] 3. `persistence` : migration, entité, mapper, repository ; tests aller-retour,
      unicité d'une mission par offre, pagination
- [x] 4. Création de la mission dans la même transaction que l'acceptation
      (`MissionService.creerDepuisAcceptation`) ; rollback si elle échoue ; une seule
      mission sous acceptations simultanées
- [x] 5. Endpoints planifier, démarrer, terminer, annuler ; la demande passe TERMINEE à la
      fin de la mission
- [x] 6. Consulter ses missions (client et artisan, paginé 20/50) et le détail d'une des
      siennes avec les coordonnées validées
- [x] 7. ArchUnit : `request` ne dépend jamais de `mission`
- [x] 8. JaCoCo 80 % lignes / 70 % branches par module, exclusions listées et justifiées
- [x] 9. PLAN.md, Journal des décisions, AGENTS.md, README à jour
- [x] 10. Scénario réel avec ./run.sh : parcours jusqu'à la demande TERMINEE, puis un
      parcours avec annulation

## Phase 5a : fermer et protéger

Spécification : `docs/phase-5a.md`.

Chantier 1 : production fermée par défaut
- [x] Variables obligatoires hors profil `dev`, échec du démarrage en les nommant
- [x] Actuator réduit à `health` ; Swagger ouvert en `dev` seulement
- [x] `X-Forwarded-*` cru seulement depuis le réseau privé, HSTS derrière HTTPS
- [x] ADMIN initial créé uniquement depuis l'environnement
- [x] Recherche de secrets dans l'historique (gitleaks, en CI)
- [x] `docs/mise-en-production.md`

Chantier 2 : défense
- [x] En-têtes : CSP stricte, `nosniff`, Referrer-Policy, Permissions-Policy, `frame-ancestors`
- [x] CORS : liste blanche de la configuration
- [x] Limitation de débit (port `LimiteurDebit`) et quotas, 429 avec `Retry-After`
- [x] Images : contenu, taille, nombre, dimensions, suppression EXIF et GPS
- [x] Un test par règle

Fin de phase
- [x] JaCoCo, ArchUnit, Spotless ; parité CI ; lancements réels en dev et en prod

## Phase 6 : site web

Spécification : `docs/phase-6.md`. Le site est dans `front/`.

- [x] Chantier A : session par cookie `HttpOnly`, protection CSRF, liste des artisans à vérifier
- [x] Chantier B : socle du front (TypeScript strict, API validée par zod, textes centralisés)
- [x] Chantier C : design (tokens, composants, accessibilité)
- [x] Chantier D : écrans public, client, artisan et administrateur
- [x] Chantier E : Playwright et axe, CI, Dependabot, service de `front/dist` documenté
- [x] Fin de phase : build complet, lancement réel, parcours déroulé
- [x] Refonte visuelle : en-tête fixe avec recherche, accueil, grilles de cartes, formulaires
      en étapes ; captures avant/après dans `docs/captures`

## Phase 7 : compléments d'authentification, vérification artisan et administration

Spécification : `docs/phase-7.md`.

- [x] 1. Bouton « œil » pour afficher ou masquer le mot de passe (connexion, inscription)
- [x] 2. SIRET contrôlé dans l'Annuaire des entreprises (port `VerificationEntreprise`)
- [x] 3. Documents de vérification privés (1 à 3, JPEG/PNG/PDF, 5 Mo), lus par l'ADMIN seul,
      supprimés après la décision ; refus avec un motif visible de l'artisan
- [x] 4. Journal d'audit en ajout seulement (port `Audit`), écran de consultation
- [x] 5. Administration des utilisateurs : liste, suspension (sessions révoquées), réactivation
- [x] 6. Administration des demandes, offres et missions : listes filtrées et paginées, masquage
      d'une demande, annulation d'une mission avec motif
- [x] 7. Écrans d'administration et de vérification côté site
- [x] 8. Playwright (artisan → document → admin approuve → offre) et axe ; fin de phase

## Phase 8 : comptes et RGPD

Spécification : `docs/phase-8.md`.

- [x] 1. Port `Courriel` et adaptateurs SMTP, journal (dev) et inactif
- [x] 2. Jetons de courriel hachés, à usage unique
- [x] 3. Confirmation de l'adresse email
- [x] 4. Mot de passe oublié (lien d'une heure, mêmes réponses)
- [x] 5. Courriels : nouvelle offre au client, offre acceptée à l'artisan
- [x] 6. Limitation de débit des routes de courriel
- [x] 7. RGPD : export, suppression du compte, pages légales modèles
- [x] 8. Journal d'audit : purge des IP, motifs jamais en clair
- [x] 9. Site : écrans, Playwright, axe ; fin de phase

## Phase 9 : refonte visuelle

Spécification : `docs/phase-9.md`.

- [x] 1. Captures reproductibles, captures « avant »
- [x] 2. Audit écran par écran et corrections de présentation
- [x] 3. Captures « après » ; fin de phase

## Phase 10 : confiance et échanges

Spécification : `docs/phase-10.md`.

- [x] 1. Avis : domaine, base, application
- [x] 2. Avis : endpoints, note sur les offres, modération
- [x] 3. Messagerie : domaine, base, application
- [x] 4. Messagerie : endpoints, signalement, limitation de débit
- [x] 5. Notifications dans l'interface et par email, préférences
- [x] 6. RGPD : export et suppression étendus
- [x] 7. Site : avis, messagerie, notifications ; fin de phase

## Phase 11 : paiement

Spécification : `docs/phase-11.md`.

- [x] 1. Paiement : domaine, base, application (séquestre)
- [x] 2. Adaptateurs Stripe (mode test), simulation et inactif
- [x] 3. Endpoints client, artisan, administration et webhook signé
- [x] 4. Site : paiement de la mission, paiements de l'artisan, tableau de bord admin
- [x] 5. docs/paiement.md, README, rapport ; fin de phase

## Phase 12 : exploitation

Spécification : `docs/phase-12.md`.

- [x] 1. Tâches planifiées : verrou en base, expiration des demandes, fichiers orphelins
- [x] 2. Antivirus des envois (port, ClamAV, faux adaptateur)
- [x] 3. Surveillance : journaux JSON, santé, métriques protégées, alertes, mesure des index
- [x] 4. Conteneurs (serveur, site, compose dev et prod avec Caddy), sauvegarde et restauration
- [x] 5. Mise en production documentée, README, rapport ; fin de phase ; rapport final

## Phase 13 : Stripe Connect (versement aux artisans)

Spécification : `docs/phase-13.md`.

- [x] 1. Domaine et base : comptes de versement, transferts, commission, port Paiement étendu
- [x] 2. Application : onboarding, transfert à la libération, relance, annulation, webhooks, audit
- [x] 3. Adaptateurs Stripe, simulation et inactif ; configuration ; relance planifiée
- [x] 4. Endpoints artisan et administration, réponses des paiements
- [x] 5. Site : versements de l'artisan, bloc de paiement, administration des versements
- [x] 6. Documentation, rapport ; fin de phase

## Phase 5 : consolidation du MVP

- [ ] Revue de sécurité : accès, validation, secrets, messages d'erreur
- [x] Revue des index et des requêtes lentes avec un jeu de données volumineux (phase 12,
      `docs/index-postgresql.md`)
- [x] Test de bout en bout : inscription -> demande -> offre -> acceptation -> mission terminée
      (Playwright, `front/e2e`, phase 6)
- [ ] Accents dans les noms du catalogue (« Electricite », « Maconnerie »...) : nouvelle migration
- [ ] Site : modifier son compte, son mot de passe, son profil artisan (l'API existe)
- [ ] Nettoyage : code mort, doublons, dépendances inutiles
- [ ] Documentation à jour : README, OpenAPI, ce plan
- [x] Swagger UI et `/v3/api-docs` inaccessibles hors développement (ouverts seulement avec le
      profil `dev` : `bahi27.securite.documentation-publique`)
- [x] HTTPS en production : HSTS, proxy de confiance, origines `https://` seulement (phase 5a ;
      le certificat et la redirection sont au reverse proxy)
- [x] En-têtes de sécurité (HSTS, `X-Content-Type-Options`, `Content-Security-Policy`) et CORS
- [ ] Rotation des jetons si le besoin apparaît (aujourd'hui : un seul jeton opaque de 24 h)
- [x] Limiter les essais de connexion par adresse IP (le verrouillage par compte existe
      déjà : 5 échecs, 15 minutes)
- [x] Rendre le port PostgreSQL configurable dans `.env` (déjà en place : `DATABASE_PORT`
      lu par `docker-compose.yml` et `application.yml`, exemples dans `.env.example`)
- [ ] Déploiement de test (Docker) sur un petit serveur
- [x] Dossier de stockage des pièces jointes : aucune valeur par défaut en production (échec
      au démarrage si `BAHI27_STOCKAGE_DOSSIER` manque) ; volume persistant à la charge de l'hébergement
- [ ] Limite de 5 pièces jointes garantie même sous envois simultanés sur une même demande
- [x] Mesurer l'index de recherche des demandes (`statut, specialite_id, cree_le`) sur un gros volume
      (phase 12 : index partiel V21)
- [ ] Quotas de pièces jointes par utilisateur
- [x] Analyse antivirus des fichiers envoyés (phase 12, ClamAV)
- [x] Nettoyage des fichiers orphelins (fichier écrit puis transaction annulée, suppression interrompue)
      (phase 12)
- [x] Limitation du débit des requêtes (envois de fichiers, offres)
- [x] Expiration automatique des demandes dont la date d'intervention souhaitée est passée (phase 12)
- [ ] Première photo dans les listes de demandes et cache HTTP des photos : une grille de 20 cartes
      coûte jusqu'à 41 requêtes, pour une limite de 120 par minute (refonte du 2026-12-06)
- [ ] Quotas de demandes et d'offres exacts même sous requêtes simultanées (aujourd'hui, quelques
      envois au même instant peuvent dépasser d'autant)
- [ ] Arrêt propre de la JVM de test : supprimer le message « Surefire is going to kill self
      fork JVM » (un thread non démon survit à la fin des tests)
- [x] Tâche d'expiration des offres avec plusieurs instances de l'application (un seul
      passage à la fois, ou verrou partagé) (phase 12 : bail en base, V20)

**Validation attendue :** le parcours complet fonctionne et je peux le démontrer.

## Après le MVP (ne pas commencer sans ordre de ma part)

Dans cet ordre probable : `review`, `messaging`, `notification`, `payment`
(avec interface `PaymentGateway`), `dispute`, conformité RGPD (export et
suppression des données), zones d'intervention multiples (table dédiée).

## Journal des décisions

Ajoute ici chaque décision technique importante (date, choix, raison).

| Date | Décision | Raison |
|---|---|---|
| 2026-11-18 | Choix de PostgreSQL 17 dans docker-compose | Version stable et supportée avec volume persistant |
| 2026-11-18 | Renommage du projet et group/packages en fr.bahi27 | Demande utilisateur pour supprimer toute mention de l'ancien nom |
| 2026-11-18 | Spotless avec Google Java Format 1.28.0 | Formatage automatique applique sur mvn verify, compatible Java 25 |
| 2026-11-18 | Testcontainers PostgreSQL 17 avec @ServiceConnection | Demarrage conteneur PostgreSQL ephemere pour les tests d'integration sans configuration manuelle de datasource |
| 2026-11-18 | Actuator HealthEndpoint et exposition web /actuator/health | Exposition des sondes de sante pour le monitoring et la supervision |
| 2026-11-18 | Springdoc OpenAPI 3.2.0 dans module app | Documentation Swagger UI et OpenAPI 3 compatible Spring Boot 4.1 |
| 2026-11-18 | GlobalExceptionHandler avec ErrorResponse unifiee | Format JSON unique d'erreur (RFC 7807 inspire), masquage des erreurs techniques |
| 2026-11-18 | Format de log standardise ISO-8601 et niveaux par package | Logs structures clairs avec horodatage precis et niveau debug pour bahi27 |
| 2026-11-18 | GitHub Actions CI avec Eclipse Temurin 21 | Verification automatique du build et des tests sur push et PR |
| 2026-11-19 | Titre et version OpenAPI lus depuis application.yml (version issue du pom.xml) | Documentation exacte sans dupliquer le numero de version |
| 2026-11-19 | Reponses 405 et 400 (JSON illisible) ajoutees au handler global | Sans elles, une methode HTTP erronee ou un JSON casse renvoyait 500 avec un message trompeur |
| 2026-11-19 | Format de log verifie par test (ISO-8601) et actuator limite a health,info | Prouve le format sans dependance supplementaire et evite l'exposition de configuration sensible |
| 2026-11-19 | JaCoCo 0.8.16 avec rapport agrege dans le module app | Mesure de couverture globale ; aucun seuil impose tant que le porteur du projet ne l'a pas choisi |
| 2026-11-19 | Seuil de couverture fixe a 70 % des lignes / 60 % des branches, verifie par module | Le goal check ne peut analyser que les classes du module courant ; chaque module de production teste donc ses propres classes |
| 2026-11-19 | Tache "module exemple" retiree du plan | Les 5 modules existants et le test ArchUnit valident deja la structure ; un module jetable aurait ajoute du code mort |
| 2026-11-19 | Classe de lancement Bahi27Application exclue de la couverture | Elle ne contient aucune logique metier (uniquement SpringApplication.run) ; la tester imposerait de demarrer un vrai serveur |
| 2026-11-19 | JUnit 5 accepte en scope test dans domain (decision du porteur du projet) | Permet de mesurer le seuil 70/60 sur chaque module tout en gardant domain sans aucune dependance de production |
| 2026-11-19 | ArchUnit 1.5.1 (scope test, module app) pour verrouiller les frontieres de couches | Une violation de couche casse le build au lieu d'etre decouverte a la relecture |
| 2026-11-19 | CI declenchee sur tout push et toute pull request (plus seulement main) | La CI couvre aussi les branches de travail comme phase-0 |
| 2026-11-19 | `AGENT.md` renomme en `AGENTS.md` ; diagrammes deplaces dans `docs/` | Reference unique et chemins reellement existants (`docs/partie-1.puml`) |
| 2026-11-19 | Healthcheck `pg_isready` sur PostgreSQL et `docker compose up -d --wait` dans les scripts | La base est vraiment prete avant le demarrage de l'application, sans boucle sleep fragile |
| 2026-11-19 | `container_name` retire de docker-compose | Un nom fixe empechait deux clones (ou deux dossiers) de demarrer en meme temps ; Docker genere desormais un nom unique par projet |
| 2026-11-19 | `run.sh` valide sur un clone propre (base arretee au prealable) | `git clone`, `./run.sh` puis `/actuator/health` = 200, Swagger UI = 200, OpenAPI titre `bahi27 API` version `0.0.1-SNAPSHOT` |
| 2026-11-19 | Domaine `user` : regles metier dans les entites (email normalise en minuscules, une seule adresse par defaut, compte non actif ne peut pas se connecter) | Les regles vivent dans `domain`, les services se contenteront d'orchestrer |
| 2026-11-19 | Pagination maison `PageRequete` / `PageResultat` dans `domain.common` | Evite toute dependance Spring Data dans le domaine et garde des noms metier |
| 2026-11-19 | `domain.common` exclu de la regle ArchUnit "domaines isoles" | C'est le noyau partage (exception, pagination), pas un domaine metier |
| 2026-11-19 | Migration `V2__utilisateur_et_adresse.sql` (email unique, index, cles etrangeres) | Le schema suit `docs/partie-1.puml` ; toute evolution passe ensuite par une migration |
| 2026-11-19 | Auto-configuration Flyway rendue explicite (`org.springframework.boot:spring-boot-flyway`) | En Spring Boot 4 l'auto-configuration Flyway est dans un module separe ; sans lui les migrations n'etaient jamais appliquees |
| 2026-11-19 | `@EntityScan` + `@EnableJpaRepositories` dans `app` (packages `fr.bahi27.persistence.user`) | Les entites et repositories vivent hors du package scanne par defaut (`fr.bahi27.app`) et n'etaient donc pas cables |
| 2026-11-19 | Jetons opaques : valeur aleatoire de 32 octets remise au client, seule son empreinte SHA-256 est stockee (table `jeton`) | Un vol de base ne permet pas de rejouer un jeton ; la revocation se fait en base (desactivation du compte, futur endpoint de deconnexion) |
| 2026-11-19 | Mots de passe haches avec BCrypt (cout 12) via `spring-security-crypto` isole dans le module `security` | Pas de Spring Security complet (pas de filtre magique) : seule la primitive de hachage est utilisee, et `domain` reste pur |
| 2026-11-19 | Verrouillage du compte : 5 echecs consecutifs => 15 minutes de blocage (compteur remis a zero apres un succes) | Ralentit les attaques par force brute sans infrastructure supplementaire |
| 2026-11-19 | Filtre `AuthentificationFilter` sur `/api/*` (sauf `/api/auth/`) : repond 401 au format d'erreur unique | Un seul point de controle ; les controllers lisent l'utilisateur depose dans la requete |
| 2026-11-19 | Jackson 3 (`tools.jackson.databind.ObjectMapper`) pour serialiser l'erreur 401 | Spring Boot 4.1 fournit Jackson 3 ; `com.fasterxml` n'est plus sur le classpath |
| 2026-11-19 | Adresses d'un utilisateur renvoyees en liste simple, sans pagination | La liste est bornee par utilisateur (adresse postale), pas par le nombre d'utilisateurs : aucune croissance illimitee a proteger |
| 2026-11-20 | La desactivation d'un compte supprime tous ses jetons dans la meme operation | Un compte desactive ne doit plus pouvoir agir avec un jeton deja emis |
| 2026-11-20 | `Utilisateur.normaliserEmail` exposee en public static | L'unicite de l'email doit etre verifiee sur la valeur normalisee, avant toute mutation de l'entite |
| 2026-11-20 | Seuil JaCoCo releve a 80 % des lignes et 70 % des branches, applique par module | Mesure du 2026-11-20 : domain 94,6 % / 92,2 %, security 85,7 %, application 100 % / 94,7 %, persistence 100 %, web 95,0 % / 95,0 %. Le seuil a ete verifie en ajoutant puis en retirant une classe non testee : le build est passe au rouge sur `application` et sur `persistence` |
| 2026-11-20 | Limitation des essais de connexion laissee en phase 5 pour la partie par adresse IP | Le verrouillage par compte est deja en place ; il manque le compteur par IP (necessite un stockage partage, donc un choix d'infrastructure) |
| 2026-11-20 | Duree de vie reelle du jeton : 24 heures (`ConnexionService.DUREE_JETON_HEURES`), sans jeton de rafraichissement | Precision de la ligne du 2026-11-19 qui annoncait 7 jours : le code applique 24 h. L'utilisateur se reconnecte a l'expiration ; un rafraichissement pourra etre ajoute si le besoin apparait |
| 2026-11-20 | Nettoyage des jetons expires par tache planifiee (`@Scheduled`, delai configurable `bahi27.jetons.nettoyage-delai-ms`, 1 h par defaut) | Sans purge, la table `jeton` grossit indefiniment. La tache est idempotente et ne touche que les jetons dont `expire_le` est passe |
| 2026-11-22 | Authentification portee par la chaine Spring Security (`spring-boot-starter-security`), refus par defaut, liste blanche explicite dans `RoutesPubliques` | Remplace le filtre servlet et l'intercepteur de roles ecrits a la main : meme logique de jetons opaques, mais un seul point de branchement. Cette ligne annule la mention "pas de Spring Security complet" du 2026-11-19 |
| 2026-11-22 | Compromis accepte : l'inscription repond "Cet email est deja utilise" (400) | Le message est necessaire pour un parcours d'inscription utilisable, mais il permet de savoir si un email possede un compte. L'inscription reste le seul endroit ou l'existence d'un compte est devoilee : la connexion repond un message unique et fait le meme travail de hachage dans les deux cas |
| 2026-11-22 | Compromis accepte : 5 echecs de connexion bloquent le compte 15 minutes, ce qui permet de bloquer le compte d'autrui | Protection contre la force brute sans stockage partage. Le blocage est court (15 minutes) et la limitation par adresse IP reste prevue en phase 5 pour reduire cet abus |
| 2026-11-22 | Deconnexion = revocation du seul jeton courant ; changement de mot de passe = revocation de tous les jetons de l'utilisateur | Une deconnexion ne doit pas fermer les autres appareils. Un changement de mot de passe doit au contraire invalider toutes les sessions : c'est le seul moyen de reprendre la main sur un compte compromis |
| 2026-11-22 | Premier ADMIN cree au demarrage uniquement depuis `BAHI27_ADMIN_EMAIL` et `BAHI27_ADMIN_MOT_DE_PASSE` ; aucune valeur par defaut dans le depot | Un compte administrateur code en dur serait un secret public. Sans variables, aucun ADMIN n'est cree et le compte Spring Security par defaut est desactive |
| 2026-11-22 | Swagger UI et `/v3/api-docs` ouverts seulement avec le profil `dev` (`bahi27.securite.documentation-publique`) | La documentation de l'API ne doit pas etre exposee en production ; le test des routes protegees verifie que ces chemins repondent 401 hors developpement |
| 2026-11-22 | `/actuator/info` retire de la liste blanche : seul `/actuator/health` reste public | Actuator expose `health` et `info` ; l'info n'a aucune raison d'etre lisible sans jeton. `RoutesPubliquesTest` verrouille la liste exacte, donc l'elargir oblige a modifier un test et a le justifier |
| 2026-11-22 | `run.sh` et `run.bat` lancent l'application avec le profil `dev` ; le profil `prod` desactive completement springdoc | Sans profil, `documentation-publique` restait a `false` et Swagger repondait 401 : la documentation etait inutilisable en local. En production, springdoc est desactive (401/404) en plus d'etre hors liste blanche |
| 2026-11-22 | Swagger declare un schema `jeton` de type `http`/`bearer` et explique le format du jeton dans la description de l'API | Le bouton Authorize doit accepter le jeton colle tel quel ; Swagger ajoute lui-meme l'en-tete `Authorization: Bearer <jeton>` |
| 2026-11-24 | La ville d'intervention vit sur `ProfilArtisan` (`villeIntervention` pour l'affichage, `villeNormalisee` en minuscules sans accents pour la recherche), avec un index composite `(statut_verification, ville_normalisee)` | Permet une recherche paginee en SQL, sans jointure entre les domaines `catalog` et `user`. La ville d'intervention est une donnee publique choisie par l'artisan, distincte de son adresse postale : la duplication est assumee |
| 2026-11-24 | Une seule ville d'intervention par profil au MVP | Un artisan multi-villes demanderait une table dediee et une recherche par jointure ; le besoin reste a confirmer (voir « Apres le MVP ») |
| 2026-11-24 | Tarif horaire strictement positif, annees d'experience superieures ou egales a 0 | Un debutant doit pouvoir decrire son profil ; un tarif nul ou negatif n'a pas de sens |
| 2026-11-25 | `ProfilArtisan` porte un `nomAffichage` (obligatoire, 2 a 80 caracteres) et la migration `V6` ajoute la colonne avec sa contrainte | La recherche publique doit afficher un nom, et le profil ne portait que la description. Le nom commercial est public par nature, contrairement a l'email et a l'identite du compte `user`. Decision validee avant codage ; les deux diagrammes sont mis a jour |
| 2026-11-25 | La recherche renvoie un DTO dedie (`ArtisanPublicReponse`) : nom d'affichage, description, ville, note moyenne, specialites avec tarif indicatif et annees d'experience | Le SIRET, l'email, le telephone et l'adresse postale ne doivent jamais sortir dans une reponse publique. Un test de reflection verrouille la liste des champs, un test d'integration verifie l'absence du SIRET et de l'email dans le corps |
| 2026-11-25 | Tri de la recherche : note moyenne decroissante puis identifiant croissant | Les mieux notes d'abord ; l'identifiant garantit une pagination stable quand plusieurs artisans ont la meme note |
| 2026-11-25 | `run.sh` construit avec `clean` et `-Djacoco.skip=true` | Le controle de couverture echoue quand aucun test ne tourne (0 % de couverture), et un `target/classes` produit par le compilateur de l'IDE etait reutilise par un build incremental au point de casser la compilation de `web`. Les seuils restent verifies par `mvn clean verify` |
| 2026-11-25 | `main` recoit la phase 1 et le tag `phase-1-terminee` est corrige | `main` etait reste sur la fin de la phase 0. Fusion `phase-1` dans `main` en `--no-ff` (arbre resultant identique a `phase-1`, build vert), tag `phase-1-terminee` deplace de `a40faea` a `335bc5b` (vraie fin de la phase 1). La phase 2 reste sur `phase-2`, `main` n'est pas fusionne avec elle |
| 2026-11-25 | Fin de la phase 2 verifiee en conditions reelles | `./run.sh` : `/actuator/health` = 200, Swagger UI = 200, `/v3/api-docs` = 200. Scenario complet en HTTP : inscription artisan 201, creation du profil 201 (statut EN_ATTENTE), verification par l'ADMIN 200 (VERIFIE), recherche par specialite et ville 200 avec DTO public sans SIRET ni email, recherche sans jeton 401, verification lancee par un ARTISAN 403, transition VERIFIE vers REFUSE refusee 400, taille de page au-dela du maximum refusee 400 |
| 2026-12-01 | Une demande en BROUILLON exige deja tous ses champs (titre, description, specialite, adresse, budget, urgence, date future) | Choix de simplicite : un brouillon incomplet n'est pas possible au MVP. La publication controle a nouveau que la date souhaitee est dans le futur |
| 2026-12-01 | Longueurs maximales : titre 120, description de demande 5 000, description d'offre 2 000 (facultative) ; prix d'une offre plafonne a 100 000 euros (10 000 000 centimes) | Bornes raisonnables pour un travail d'artisan ; valide par le porteur du projet |
| 2026-12-01 | `Offre.artisanId` designe le profil artisan (`profil_artisan.id`) | Suit le lien `ProfilArtisan -> Offre` du diagramme |
| 2026-12-01 | Port `Transaction` (`domain.common`), implemente dans `persistence` avec `TransactionTemplate` | `application` n'a aucune dependance Spring : un cas d'usage qui ecrit plusieurs lignes (acceptation) doit pourtant etre atomique. La transaction enveloppe tout le cas d'usage, lectures comprises ; une transaction imbriquee rejoint la premiere |
| 2026-12-01 | Ville et code postal copies dans la demande (`LieuDemande`), avec `adresseId` ; `AdresseService.trouverLieuIntervention` repond 404 sans distinguer adresse absente et adresse d'autrui | L'artisan voit ville et code postal sans jamais lire l'adresse complete ; aucune jointure entre domaines. Pas de cle etrangere sur `adresse_id` : la demande garde sa copie si l'adresse est supprimee |
| 2026-12-01 | Verrouillage optimiste (`@Version`) sur `demande` et `offre`, traduit dans `persistence` en `ConflitDeConcurrenceException` (409) | Toute acceptation fait passer la demande de PUBLIEE a ATTRIBUEE : deux acceptations simultanees se heurtent sur la version de la demande. JPA standard, pas propre a PostgreSQL. Meme protection pour accepter/annuler et accepter/expirer |
| 2026-12-01 | Phase 4 : la mission sera creee par `MissionService.creerDepuisAcceptation`, qui appelle `OffreService.accepter` dans la meme transaction | `request` ne depend jamais de `mission`, aucune interface supplementaire. Les offres ACCEPTEE creees avant la phase 4 n'ont pas de mission : acceptable, aucune donnee de production |
| 2026-12-01 | Demandes vues par l'artisan : `ProfilArtisanService.consulterHabilitation` renvoie un record (profil, verifie, specialites) ; artisan sans profil ou non verifie = 403 | Le domaine `request` n'utilise jamais les classes de `catalog`, seulement un record de son service d'application |
| 2026-12-02 | `RessourceIntrouvableException` (404) et `AccesInterditException` (403) dans `domain.common`, traduites par le gestionnaire global ; 409 pour `ConflitDeConcurrenceException` | Ressource d'autrui = 404 sans distinction ; un artisan non verifie a le bon role mais pas le droit de lister (403) |
| 2026-12-02 | Envoi de fichier : 413 au-dela de 5 Mo (limite multipart Spring), 400 si le champ `fichier` manque, 415 pour un autre type de contenu | Sans ces reponses, ces cas tombaient dans l'erreur generique 500 |
| 2026-12-02 | Module `storage` : fichiers a plat sous une cle UUID, toute cle non UUID refusee avant le disque, dossier cree au premier envoi ; valeur par defaut `donnees/pieces-jointes` dans `application.yml` | La valeur par defaut evite de forcer la propriete dans chaque test ; en production elle devra disparaitre (phase 5) |
| 2026-12-02 | Une piece jointe est enregistree en base puis ecrite sur disque dans la meme transaction ; telechargement en `attachment` avec `nosniff` | Un echec d'ecriture annule la ligne ; un fichier orphelin reste possible si la validation echoue apres l'ecriture (nettoyage en phase 5) |
| 2026-12-02 | Routes : `/api/clients/moi/**` reserve au role CLIENT, `/api/artisans/moi/**` au role ARTISAN | Un seul role par endpoint ; le telechargement d'une photo a donc une route client et une route artisan |
| 2026-12-02 | Regle d'acces d'un artisan dans le record de domaine `AccesArtisan` ; `DemandeArtisanService` la partage avec les pieces jointes et les offres | Verifie et de la specialite tant que la demande est publiee, puis seulement l'artisan retenu ; `Demande.java` restait sous 300 lignes |
| 2026-12-02 | Le detail d'une demande vu par l'artisan (`GET /api/artisans/moi/demandes/{id}`) renvoie aussi la description de ses photos | Sans lui, l'artisan ne connait pas les identifiants des photos a telecharger |
| 2026-12-02 | Unicite d'une offre par artisan et par demande : verifiee par le service, garantie par la contrainte `uk_offre_demande_artisan`, traduite en erreur metier 400 dans `persistence` | Deux envois simultanes du meme artisan ne peuvent pas creer deux offres |
| 2026-12-02 | Retirer son offre reste possible pour un artisan qui n'est plus verifie ; proposer et modifier exigent le statut VERIFIE | Retirer est un renoncement, sans risque pour le client |
| 2026-12-02 | Offres recues par le client paginees (20 par defaut, 50 maximum), les plus recentes d'abord ; profils lus en une seule requete (`ProfilArtisanRepository.trouverParIds`) | Pas une requete par offre affichee |
| 2026-12-02 | Expiration des offres : lot de 500 offres par passage, une transaction par offre, delai `bahi27.offres.expiration-delai-ms` (10 minutes par defaut) | Une offre acceptee ou retiree entre-temps est ignoree sans bloquer les autres |
| 2026-12-02 | Test de concurrence : deux acceptations simultanees ; la perdante a recu 409 (conflit de version sur la demande) lors de l'execution du 2026-12-02 | Exactement une offre ACCEPTEE en base, l'autre REFUSEE, la demande ATTRIBUEE |
| 2026-12-02 | Fin de la phase 3 verifiee en conditions reelles | `./run.sh` (profil `dev`) : health, Swagger UI et `/v3/api-docs` = 200. Scenario HTTP : client, demande en BROUILLON, photo PNG (201, `image/png`), publication, deux artisans crees et verifies par un ADMIN (cree au demarrage depuis des variables temporaires), demande visible des artisans sans nom, email, telephone ni rue du client, telechargement de la photo (200, `nosniff`, `attachment`), deux offres, offres recues sans SIRET, email, telephone ni nom legal, acceptation 200 (offre ACCEPTEE, l'autre REFUSEE, demande ATTRIBUEE), seconde acceptation 400, artisan non retenu 404, sans jeton 401 : 28 controles, 0 echec |
| 2026-12-02 | Uniformisation des introuvables de `user` et `catalog` (branche `fix/introuvable-404`) : identifiant dans l'adresse ou ressource liee a l'utilisateur connecte = 404 ; reference invalide dans le corps (categorieId, specialiteId) = 400 | Meme regle que `request`. Exception validee a l'etape B : l'adresse d'intervention citee dans le corps d'une demande reste 404 (`AdresseService.trouverLieuIntervention`), pour ne pas distinguer une adresse absente d'une adresse d'autrui |
| 2026-12-02 | Etape B de la phase 4 validee : l'artisan planifie, demarre (date planifiee exigee, sans attendre cette date) et termine ; le client annule en PLANIFIEE, l'artisan en PLANIFIEE ou EN_COURS ; aucune action sur une mission n'exige le statut VERIFIE | Un artisan qui perd sa verification en cours de route ne doit pas bloquer le client |
| 2026-12-02 | Annuler une mission passe la demande a ANNULEE, sans reouverture ni motif ; l'offre reste ACCEPTEE. `Demande.terminer` et `Demande.annulerAttribution` partent d'ATTRIBUEE et sont separees de `annuler` | L'annulation d'une demande par le client reste refusee apres attribution : elle passe par la mission |
| 2026-12-02 | Suppression douce des adresses (`supprimee_le`), et adresse complete copiee dans la mission a sa creation | Une adresse supprimee entre la publication et l'acceptation ne bloque pas l'acceptation |
| 2026-12-02 | Coordonnees pendant PLANIFIEE et EN_COURS seulement : prenom, telephone et adresse du client pour l'artisan ; nom d'affichage et telephone de l'artisan pour le client. Le telephone est lu a l'affichage, jamais copie | Sans messagerie, ils doivent pouvoir se joindre ; jamais l'email, le SIRET ni le nom legal |
| 2026-12-02 | La route d'acceptation garde son URL mais passe dans `web.mission` | `request` ne doit jamais dependre de `mission` |
| 2026-12-02 | Les listes de missions ne contiennent que les champs de la mission (ville, prix, dates, statut) ; titre de la demande et coordonnees sont dans le detail | Aucune coordonnee en liste et aucune requete supplementaire par ligne |
| 2026-12-02 | `MissionRepository.trouverParUtilisateur` deduit le client de la demande et l'artisan de l'offre par sous-requetes standard | Pas de colonne client ni artisan en double dans `mission` |
| 2026-12-02 | `AttributionService` (module `request`) est la seule porte de `mission` vers une demande ; il rend le record `Attribution` | Echanges par identifiants et records, jamais par entites |
| 2026-12-02 | Le test du format de log accepte `Z` ou `+hh:mm` | La CI GitHub tourne en UTC et echouait sur toutes les branches |
| 2026-12-02 | Fin de la phase 4 verifiee en conditions reelles | `./run.sh` puis deux parcours HTTP : mission terminee (47 controles) et mission annulee par le client (40 controles), adresse supprimee avant l'acceptation dans les deux cas, statuts et non-fuite controles a chaque etape : 0 echec |
| 2026-12-03 | Swagger : chaque route protegee declare exiger le jeton, d'apres `RoutesPubliques` ; en profil `dev`, le jeton saisi survit au rechargement de la page | Sans cette declaration, Swagger gardait le jeton saisi dans Authorize sans jamais l'envoyer : 401 sur toutes les routes protegees |
| 2026-12-03 | Nom du produit : Fixio (titre de l'API, README, interface). Les packages `fr.bahi27` et le prefixe de variables `BAHI27_` ne changent pas | Renommer le code n'apporte rien a l'utilisateur et toucherait tous les fichiers |
| 2026-12-03 | Sans profil = production : seules les valeurs de `application-dev.yml` ont un defaut. `VerificationVariablesObligatoires` controle les variables avant toute connexion a la base | Un oubli de profil ne doit jamais ouvrir l'application. Les tests recoivent ces variables par Surefire, comme un vrai lancement |
| 2026-12-03 | `BAHI27_STOCKAGE_DOSSIER` est aussi obligatoire, et les origines doivent etre en `https://` (sauf `localhost`) | Un dossier implicite finirait dans un conteneur jetable ; une origine en clair laisserait circuler la session |
| 2026-12-03 | Limitation de debit : fenetre glissante en memoire, par utilisateur connecte, sinon par adresse IP (bloc /64 en IPv6) ; l'adresse vient de `X-Forwarded-For` seulement si l'appelant est une adresse privee | Une seule instance au MVP. Un client ne peut ni falsifier son adresse, ni contourner la limite en changeant d'adresse IPv6 |
| 2026-12-03 | Les tests annoncent un visiteur different par requete avec `X-Forwarded-For` au lieu d'assouplir les limites | Les limites testees sont celles du vrai lancement |
| 2026-12-03 | Quota de demandes ouvertes = BROUILLON + PUBLIEE ; quota d'offres = EN_ATTENTE ; 429 avec `Retry-After: 3600` | Sans compter les brouillons, le quota serait sans effet. Le nombre de photos (400) et leur taille (413) gardent les codes de la phase 3 : attendre n'y changerait rien |
| 2026-12-03 | Photos JPEG et PNG reconstruites avec ImageIO a partir de leurs pixels, apres application de l'orientation EXIF ; 25 millions de pixels au plus, deux traitements a la fois | Suppression certaine de toute metadonnee ; sans l'orientation, les photos de telephone s'afficheraient couchees ; une petite image peut annoncer des milliards de pixels |
| 2026-12-03 | WebP : blocs de pixels recopies, tous les autres abandonnes, sans re-encodage ; images animees refusees | Java ne sait ni lire ni ecrire le WebP, et une bibliotheque aurait ete une dependance de plus. Les metadonnees disparaissent aussi surement |
| 2026-12-03 | Site web : cookie de session `HttpOnly` (`__Host-` et `Secure` hors `dev`) demandé par l'en-tête `X-Fixio-Client: web` à la connexion | Les outils et Swagger gardent le jeton `Bearer` sans changement ; le site ne voit jamais de jeton |
| 2026-12-03 | Jeton CSRF dérivé du jeton de session (HMAC-SHA256), sans stockage, vérifié en plus de l'en-tête `Origin` | Un jeton par session, rien à nettoyer en base, et un jeton volé ne sert pas à une autre session |
| 2026-12-03 | `GET /api/auth/session` et `GET /api/csrf` exigent une session ; `GET /api/admin/artisans` ajouté pour l'ADMIN | Aucune route publique nouvelle ; sans liste, l'écran de vérification demandé était impossible |
| 2026-12-03 | `front/dist` est servi par le reverse proxy, pas par l'application Java | Pas de route publique en plus dans l'API, et le site se met à jour sans recompiler le serveur |
| 2026-12-03 | Playwright teste le site construit, avec les mêmes en-têtes de sécurité qu'en production, et un visiteur a sa propre adresse IP | Une page bloquée par la CSP se voit avant la mise en ligne ; les limites de débit restent les vraies |
| 2026-12-03 | Contour des champs #6B7488 au lieu du #D5DAE3 des bordures ; anneau sombre autour du focus jaune | Les couleurs demandées n'atteignent pas le contraste de 3:1 exigé autour d'un champ et du focus |
| 2026-12-03 | Page « Mon profil artisan » ajoutée (SIRET, métiers) | Sans profil vérifié, un artisan ne peut voir aucune demande |
| 2026-12-03 | Paquets npm hors liste : @vitejs/plugin-react, jsdom, @testing-library/dom, types, et @axe-core/playwright (MPL-2.0) | Outils de développement seulement, absents du site livré ; axe est demandé par `docs/phase-6.md` |
| 2026-12-06 | Refonte visuelle : fond blanc, bleu seule couleur d'accent, rayon 8 px, corps de texte 16 px au lieu de 18 px, bordure bleue sous l'en-tête retirée | Demande du porteur : un site d'annonces moderne plutôt qu'un site administratif. Focus jaune, contrastes et boutons de 48 px conservés |
| 2026-12-06 | La recherche de l'en-tête cherche un métier dans le catalogue public et mène au formulaire de demande ; masquée pour l'artisan et l'administrateur | Aucune route ne permet de chercher dans les demandes, et aucune route publique nouvelle sans accord |
| 2026-12-06 | Accueil du visiteur sans « dernières demandes » : garanties en libellés courts à la place | Les demandes ne se lisent que connecté ; les montrer à un visiteur exigerait une route publique |
| 2026-12-06 | Vignette d'une carte : photos de la demande lues à l'approche de l'écran, gardées pour la session | Les listes ne donnent aucune photo ; chaque carte coûte jusqu'à deux requêtes, comptées dans la limite de 120 par minute |
| 2026-12-13 | Phase 6 fusionnée dans `main` et taguée `phase-6-terminee` par l'agent | Demande explicite du porteur (« fait le toi même ») ; la phase 5a n'a pas de tag |
| 2026-12-13 | Bouton œil : `aria-label` fixe (« Afficher le mot de passe ») et `aria-pressed` | Motif ARIA d'un bouton bascule : changer le libellé en plus de l'état ferait lire deux fois le changement |
| 2026-12-13 | Annuaire des entreprises consultatif : seul un établissement FERME bloque ; INTROUVABLE (entreprise non diffusible) et NON_CONTROLE (panne, délai 3 s) laissent passer et sont montrés à l'admin. Adaptateur HTTP dans `app`, drapeau `BAHI27_ANNUAIRE_ACTIF` | Option la plus sûre sans bloquer les artisans légitimes ; aucun nouveau module Maven |
| 2026-12-13 | Documents de vérification dans un sous-dossier privé du stockage, images réencodées (métadonnées retirées), PDF gardés tels quels ; supprimés 7 jours après la décision (purge horaire) ; l'artisan peut retirer les siens | Espace privé demandé, délai configurable ; pas d'antivirus disponible |
| 2026-12-13 | Refus avec motif (5 à 500 caractères) ; nouvel examen explicite par l'artisan après correction | Un refus n'est plus définitif : l'artisan lit le motif et corrige |
| 2026-12-13 | Journal d'audit : table en ajout seulement, protégée aussi par un déclencheur ; aucune purge ; connexions non journalisées | Exigence d'immuabilité ; la durée de conservation des IP reste à décider (RGPD) |
| 2026-12-13 | Un compte ADMIN ne peut pas être suspendu ; la liste des comptes montre l'email masqué, la recherche se fait sur l'email complet | Évite qu'un admin bloque les autres ; minimise l'exposition des emails |
| 2026-12-13 | Masquage : seule une demande PUBLIEE se masque ; masquée, elle disparaît pour les artisans (404), ne reçoit ni n'accepte plus d'offre, reste visible du client avec un bandeau | Modération sans perte de données pour le client |
| 2026-12-13 | Annulation d'une mission par l'admin (planifiée ou en cours) avec motif obligatoire lu par les deux participants ; la demande passe ANNULEE comme pour une annulation par un participant | Même effet que le flux existant, motif en plus |
| 2026-12-13 | Modèle de données : V10 (journal), V11 (suivi de vérification), V12 (documents), V13 (masquage, motif d'annulation) | Autonomie accordée pour la phase 7 ; aucune migration appliquée n'est modifiée |
| 2026-12-14 | Phase 8 : port `Courriel` (SMTP en tache de fond, journal en `dev` seulement, inactif sur choix explicite) ; liens `#jeton=` haches en base, usage unique, 48 h (confirmation) et 1 h (reinitialisation) ; memes reponses 202 que l'email existe ou non | Le jeton ne part jamais au serveur dans l'URL ni le Referer ; une panne SMTP n'echoue jamais l'action et ne change pas la duree de reponse |
| 2026-12-14 | Phase 8 : suppression du compte = anonymisation (email `compte-supprime-{id}@supprime.invalid`, SIRET nul, rues effacees, statut DESACTIVE), refusee (400) si une mission est planifiee ou en cours ; fichiers effaces apres la transaction | L'historique des missions terminees reste coherent pour l'autre participant, sans donnee personnelle |
| 2026-12-14 | Phase 8 : motifs libres journalises « motif fourni » ; adresses IP du journal effacees apres `BAHI27_AUDIT_CONSERVATION_IP` (90 jours par defaut), seule modification admise par le declencheur (V15) | Le journal reste en ajout seul pour tout le reste |
| 2026-12-14 | Phase 9 : la refonte de la phase 6 couvrait déjà la consigne ; audit sur captures, trois écarts corrigés (exemple de recherche coupé, pied de page, bouton de suppression du compte) | Aucune logique touchée ; accueil visiteur sans grille des dernières demandes (route publique nouvelle interdite sans accord) |
| 2026-12-14 | Phase 10 : une seule branche `feature/mission-confiance-echanges` pour avis, messagerie et notifications (écart à « une branche par tâche ») | Les trois tâches modifient les mêmes services de mission et la même configuration ; des branches séparées auraient produit des fusions croisées |
| 2026-12-14 | Phase 10 : avis seulement après une mission TERMINEE, un par mission (contrainte unique V16) ; masqué par l'admin, il sort de la moyenne ; l'artisan ne voit jamais l'identité du client | Moyenne recalculée dans la transaction du dépôt et du masquage |
| 2026-12-14 | Phase 10 : messagerie ouverte de l'acceptation à la fin ou l'annulation (close ensuite, 400) ; texte seul, 1000 caractères ; tout email ou numéro de 9 chiffres ou plus est refusé (400) pendant toute la mission, pas seulement avant la planification ; 30 messages par heure et par compte | Règle la plus simple et la plus sûre : les coordonnées passent par le détail de mission, jamais par les messages |
| 2026-12-14 | Phase 10 : notifications dans le site pour tout événement ; email seulement si l'adresse est confirmée et la catégorie (offres, messages, missions) acceptée ; un seul email tant qu'un message de la mission reste non lu | Évite les rafales ; les notifications restent visibles même sans email |
| 2026-12-14 | Phase 10 : suppression du compte = notifications et préférences effacées, texte des messages remplacé par « Message supprime », commentaire des avis retiré en gardant la note | La moyenne de l'artisan et l'historique de la conversation restent cohérents |
| 2026-12-14 | Phase 11 : séquestre simple EN_ATTENTE → PAYE → LIBERE (dû à l'artisan) ou REMBOURSE ; paiement proposé dans le détail de mission après l'acceptation, exigé avant le démarrage (400) ; annulation = remboursement intégral, un échec de Stripe laisse PAYE et l'admin relance | L'acceptation ne change pas ; aucun virement automatique (Stripe Connect est une décision humaine, `docs/paiement.md`) |
| 2026-12-14 | Phase 11 : `BAHI27_PAIEMENT_MODE` = `inactif` par défaut, `stripe` (clés obligatoires, clé live refusée sans `BAHI27_STRIPE_LIVE=true`), `simulation` refusé hors `dev` ; adaptateur Stripe en HTTP sans bibliothèque | Aucune dépendance ajoutée ; un déploiement existant ne change pas de comportement |
| 2026-12-14 | Phase 11 : route publique `POST /api/paiements/webhook` (exigée par la consigne « webhooks signés ») : signature HMAC-SHA256 avec 5 min de tolérance, sans CSRF, idempotente par identifiant d'événement ; litige Stripe = drapeau qui bloque la confirmation du client, l'admin tranche | Seule route publique nouvelle de la phase |
| 2026-12-14 | Phase 12 : verrou maison des tâches planifiées (table `verrou_tache`, V20, `INSERT … ON CONFLICT DO UPDATE … WHERE jusqua <= maintenant`), bail un peu plus court que la période, jamais rendu | Aucune dépendance (pas de ShedLock) ; une seule exécution par période à plusieurs instances |
| 2026-12-14 | Phase 12 : demandes publiées annulées si la date souhaitée est passée ou sans changement depuis 60 jours (`BAHI27_DEMANDES_EXPIRATION`), offres en attente refusées ; pas de notification (nouveau type = contrainte V18 et site à changer) | Statut ANNULEE existant, aucune contrainte modifiée |
| 2026-12-14 | Phase 12 : port `Antivirus` (demandé par la consigne), ClamAV en TCP sans bibliothèque ; `inactif` par défaut, `clamav` dans le compose de production ; infecté 400, injoignable 503 | Dans le doute on refuse ; un déploiement existant ne change pas |
| 2026-12-14 | Phase 12 : `/actuator/metrics` réservé à l'ADMIN, jamais transmis par le proxy ; Prometheus proposé (micrometer-registry-prometheus, Apache 2.0) mais non ajouté ; journaux JSON par `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs` (Spring Boot) | Aucune dépendance ajoutée |
| 2026-12-14 | Phase 12 : index partiel V21 des demandes publiées (18,8 → 0,3 ms) et missions d'un utilisateur en `union all` (9 → 0,2 ms), mesurés sur 200 000 demandes | `docs/index-postgresql.md` |
| 2026-12-14 | Phase 12 : images distroless (serveur) et nginx-unprivileged (site), Caddy en reverse proxy ; limiteur de débit laissé en mémoire, options à plusieurs instances documentées | `docs/mise-en-production.md` |
| 2026-12-15 | Phase 13 : comptes Express, paiement et transfert séparés, transfert préparé dans la transaction de la libération, réservé puis tenté hors transaction avec une clé d'idempotence stable ; commission entière arrondie au profit de l'artisan ; deux secrets de webhook ; Stripe toujours par HTTP (le SDK n'était pas présent) | Détail et raisons dans `docs/decisions/` |
| 2026-12-15 | Phase 13 : un paiement libéré se rembourse tant que le versement n'est pas fait ; un litige ouvert après la libération retient le versement automatique ; un remboursement ou une annulation partiels faits dans Stripe sont ignorés | La plateforme ne doit jamais payer deux fois |
