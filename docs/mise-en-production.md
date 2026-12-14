# Mise en production de Fixio

Écrit pour la personne qui installe et exploite Fixio. La voie recommandée est un serveur
unique avec Docker Compose (`deploiement/docker-compose.prod.exemple.yml`). Une
installation sans Docker reste possible : voir la fin du document.

## Vue d'ensemble

```
Internet ──443──> Caddy (HTTPS automatique, en-têtes de sécurité)
                    ├── /api/*  ──> app (Java, port 8080, image distroless, non root)
                    │                ├── postgres (PostgreSQL 17, volume pgdata)
                    │                ├── clamav  (analyse des fichiers envoyés)
                    │                └── volume fichiers (photos, documents des artisans)
                    └── le reste ──> site (nginx sans root, fichiers du site)
```

- Seul Caddy est exposé, sur les ports 80 et 443.
- L'application, la base, ClamAV et `/actuator` ne sont **jamais joignables depuis
  Internet**.

## Étapes manuelles, dans l'ordre

### 1. Décisions et comptes à ouvrir

- [ ] **Hébergeur** et serveur Linux, en UE de préférence (RGPD) : 2 vCPU et 40 Go de
      disque.
  - Mémoire : 4 Go au minimum. ClamAV consomme à lui seul plusieurs Go, davantage
    pendant le rechargement des signatures. Vérifier la recommandation actuelle de
    l'image `clamav/clamav` avant de choisir.
- [ ] **Nom de domaine.**
- [ ] **Fournisseur d'e-mails transactionnels** (SMTP avec STARTTLS).
- [ ] **Stockage hors du serveur** pour les sauvegardes, par exemple un stockage objet
      chez un autre fournisseur.
- [ ] **Juriste** pour les CGU, la politique de confidentialité, les mentions légales et
      le paiement.
- [ ] **Stripe** : seulement quand le paiement en ligne sera ouvert (étape 12).

### 2. Préparer le serveur

- [ ] Créer un compte d'administration avec une clé SSH, et désactiver la connexion SSH
      par mot de passe et celle de root.
- [ ] Pare-feu : ouvrir seulement 22 (de préférence depuis des adresses connues), 80 et
      443 (TCP), et 443 en UDP pour HTTP/3.
- [ ] Mises à jour de sécurité automatiques du système.
- [ ] Installer Docker Engine et son extension Compose (paquets officiels de Docker).

### 3. DNS

- [ ] Enregistrement `A` (et `AAAA` en IPv6) du domaine vers l'adresse du serveur.
- [ ] Attendre la propagation : `dig +short exemple.fr` doit rendre l'adresse du
      serveur. Caddy ne peut obtenir le certificat qu'à cette condition.

### 4. E-mails

- [ ] Chez le fournisseur : domaine d'expédition authentifié (SPF, DKIM, DMARC).
      Relever l'hôte, le port, l'utilisateur et le mot de passe SMTP.

### 5. Code et secrets

```sh
sudo mkdir -p /opt/fixio && sudo chown "$USER" /opt/fixio && cd /opt/fixio
git clone <dépôt> . && git checkout <tag de la version>
cp deploiement/docker-compose.prod.exemple.yml docker-compose.prod.yml
cp deploiement/prod.env.exemple prod.env && chmod 600 prod.env
openssl rand -base64 32   # une fois pour POSTGRES_PASSWORD, une fois pour le mot de passe ADMIN
```

- [ ] Remplir `prod.env` : domaine, e-mail ACME, base, compte ADMIN, SMTP.
- [ ] Garder `BAHI27_PAIEMENT_MODE=inactif`.
- [ ] Ne jamais versionner `prod.env`, et en garder une copie dans un coffre de mots de
      passe.

### 6. Premier démarrage

```sh
docker compose -f docker-compose.prod.yml --env-file prod.env up -d --build
docker compose -f docker-compose.prod.yml logs -f app caddy
```

- Les migrations de la base s'appliquent seules.
- S'il manque une variable obligatoire, l'application s'arrête en la nommant.
- Le compte ADMIN est créé au premier démarrage. Changer la variable ensuite ne change
  pas son mot de passe.
- ClamAV télécharge ses signatures au premier démarrage, ce qui prend plusieurs minutes.
  Pendant ce temps, les envois de photos et de documents répondent 503 (« L'analyse
  antivirus ne répond pas »).
- Caddy obtient le certificat dans la minute qui suit, si le DNS est prêt.

### 7. Contrôles

- [ ] `https://exemple.fr` affiche l'accueil. `http://exemple.fr` redirige vers HTTPS.
- [ ] `https://exemple.fr/actuator/health` **n'affiche pas** de JSON (l'adresse n'est pas
      transmise). La santé se lit depuis le serveur, sur le réseau Docker :
      `docker compose -f docker-compose.prod.yml exec caddy wget -qO- http://app:8080/actuator/health/readiness`
      doit répondre `{"status":"UP"}`.
- [ ] Se connecter avec le compte ADMIN.
- [ ] « Mot de passe oublié » sur un compte de test : l'e-mail arrive.
- [ ] Déposer une demande avec une photo : l'envoi passe, donc ClamAV répond.
- [ ] `docker compose -f docker-compose.prod.yml ps` : aucun service ne redémarre en
      boucle.

### 8. Sauvegardes quotidiennes

Les scripts tournent dans l'image `postgres:17-alpine`, qui contient `pg_dump`. Rien n'est
à installer sur le serveur.

Créer `/opt/fixio/sauvegarde.env` (`chmod 600`) :

```
PGHOST=postgres
PGUSER=<POSTGRES_USER>
PGPASSWORD=<POSTGRES_PASSWORD>
PGDATABASE=<POSTGRES_DB>
FIXIO_FICHIERS=/fichiers
FIXIO_SAUVEGARDE_JOURS=14
```

Tâche cron quotidienne (`crontab -e`) :

```
15 3 * * * docker run --rm --network fixio_default --env-file /opt/fixio/sauvegarde.env -v fixio_fichiers:/fichiers:ro -v /opt/fixio/deploiement:/scripts:ro -v /var/backups/fixio:/sauvegardes postgres:17-alpine sh /scripts/sauvegarde.sh /sauvegardes
```

- Chaque nuit :
  - la base (`fixio-<date>.dump`) ;
  - les fichiers (`fichiers-<date>.tar.gz`) ;
  - leurs empreintes (`fixio-<date>.sha256`).
- Les fichiers sont lisibles par root seulement, et gardés 14 jours sur place.
- [ ] **Copie hors du serveur, chiffrée.** Choisir l'outil, par exemple `restic` vers un
      stockage objet, ou `age`/`gpg` puis `rclone`. Les sauvegardes contiennent des
      données personnelles et les documents d'identité des artisans. Durée de
      conservation à fixer avec le juriste (par exemple 30 jours).
- [ ] Alerte si aucune sauvegarde de moins de 26 heures (`docs/surveillance.md`).

### 9. Restauration, testée pour de vrai

Une sauvegarde jamais restaurée ne compte pas. À faire avant l'ouverture, puis chaque
trimestre, sur une autre machine ou dans une base séparée :

```sh
# Base vide à côté de la vraie, et volume de fichiers vide
docker compose -f docker-compose.prod.yml exec postgres createdb -U <POSTGRES_USER> essai_restauration
docker volume create fixio_essai_fichiers
docker run --rm --network fixio_default --env-file /opt/fixio/sauvegarde.env \
  -e PGDATABASE=essai_restauration -e FIXIO_RESTAURATION_CONFIRMEE=oui \
  -v fixio_essai_fichiers:/fichiers -v /opt/fixio/deploiement:/scripts:ro \
  -v /var/backups/fixio:/sauvegardes:ro postgres:17-alpine \
  sh /scripts/restauration.sh /sauvegardes/fixio-<date>.dump
```

- Comparer le nombre de lignes des tables entre les deux bases, puis supprimer la base et
  le volume d'essai.
- Le script vérifie les empreintes avant de toucher à quoi que ce soit, et refuse de
  tourner sans `FIXIO_RESTAURATION_CONFIRMEE=oui`.
- **Restauration réelle** :
  1. arrêter `app` ;
  2. lancer la même commande sur la vraie base (`PGDATABASE` de `sauvegarde.env`) et sur
     le volume `fixio_fichiers` ;
  3. redémarrer `app`.
- Essai fait le 2026-12-14 :
  - sauvegarde d'une installation complète, puis restauration dans une base et un volume
    neufs ;
  - les 22 tables ont le même nombre de lignes ;
  - l'empreinte de l'ensemble des fichiers est identique ;
  - sans confirmation, le script refuse (code 2).

### 10. Surveillance et alertes

- [ ] Choisir l'outil (service de supervision externe, Grafana, alertes de l'hébergeur),
      puis mettre en place les alertes de `docs/surveillance.md` : site, base, erreurs
      5xx, disque, sauvegardes, certificat, antivirus, remboursements à relancer.
- [ ] Journaux : `docker compose logs`, au format JSON (ECS) sur `app`. Prévoir leur
      collecte et leur rotation (pilote `local` ou `json-file` avec `max-size`).
- [ ] Activer `pg_stat_statements` et en faire une revue mensuelle
      (`docs/index-postgresql.md`).

### 11. Validation juridique

- [ ] Faire valider les textes MODÈLES (CGU, confidentialité, mentions légales,
      `front/src/textesLegaux.ts`) et compléter les passages entre crochets.
- [ ] Confirmer les durées de conservation :
  - adresses IP du journal d'audit : 90 jours ;
  - documents des artisans : 7 jours après la décision ;
  - demandes inactives annulées : 60 jours ;
  - sauvegardes.
- [ ] Registre des traitements, liste des sous-traitants (hébergeur, SMTP, Stripe,
      stockage des sauvegardes).

### 12. Paiement en ligne (plus tard)

Suivre `docs/paiement.md` dans l'ordre : Stripe en test, recette, versement aux artisans,
validation juridique et fiscale, puis passage en live. D'ici là, garder
`BAHI27_PAIEMENT_MODE=inactif`.

### 13. Ouverture

- [ ] Dernière sauvegarde et restauration d'essai réussies, alertes actives, textes
      validés.

## Mise à jour d'une version

1. Lire le rapport de la version (`docs/rapports/`) : migrations, nouvelles variables.
2. Faire une sauvegarde à la main (commande de l'étape 8).
3. `git fetch && git checkout <nouveau tag>`
4. `docker compose -f docker-compose.prod.yml --env-file prod.env up -d --build`
5. Contrôles de l'étape 7.

Les migrations ne sont jamais modifiées une fois publiées. Un retour en arrière de code
après une migration demande de restaurer la sauvegarde faite avant la mise à jour.

## Variables d'environnement

Obligatoires, avec le profil `prod` comme sans profil. S'il en manque une,
l'application s'arrête et la nomme. Le compose d'exemple les remplit à partir de
`prod.env`.

| Variable | Contenu | Exemple |
| --- | --- | --- |
| `DATABASE_URL` | adresse JDBC de PostgreSQL 17 | `jdbc:postgresql://postgres:5432/fixio` |
| `DATABASE_USERNAME` | compte de la base, propre à Fixio | `fixio` |
| `DATABASE_PASSWORD` | mot de passe de ce compte | long et aléatoire |
| `BAHI27_ORIGINES_AUTORISEES` | origines du site, séparées par des virgules ; `https://` obligatoire, joker `*` refusé | `https://exemple.fr` |
| `BAHI27_ADMIN_EMAIL` | e-mail du premier administrateur | |
| `BAHI27_ADMIN_MOT_DE_PASSE` | son mot de passe, 12 caractères au moins | long et aléatoire |
| `BAHI27_STOCKAGE_DOSSIER` | dossier des fichiers, sur un volume persistant et sauvegardé (fixé par l'image Docker) | `/var/lib/fixio/pieces-jointes` |
| `BAHI27_SMTP_HOTE` | serveur SMTP (STARTTLS exigé), obligatoire en mode `smtp` | `smtp.fournisseur.fr` |
| `BAHI27_COURRIEL_EXPEDITEUR` | adresse d'expédition, obligatoire en mode `smtp` | `ne-pas-repondre@exemple.fr` |

Facultatives :

| Variable | Contenu | Par défaut |
| --- | --- | --- |
| `BAHI27_ANNUAIRE_ACTIF` | contrôle du SIRET dans l'Annuaire des entreprises (`recherche-entreprises.api.gouv.fr`, délai 3 s). `false` : aucun appel, résultat « non contrôlé » | `true` |
| `BAHI27_COURRIEL_MODE` | `smtp` ou `inactif` (aucun e-mail : confirmation et mot de passe oublié inutilisables). `journal` est refusé hors `dev` | `smtp` |
| `BAHI27_SMTP_PORT` | port SMTP (STARTTLS) | `587` |
| `BAHI27_SMTP_UTILISATEUR` / `BAHI27_SMTP_MOT_DE_PASSE` | identifiants SMTP (secrets) | aucun |
| `BAHI27_AUDIT_CONSERVATION_IP` | conservation des adresses IP du journal d'audit, puis oubli automatique | `90d` |
| `BAHI27_DEMANDES_EXPIRATION` | une demande publiée sans changement depuis cette durée (ou dont la date souhaitée est passée) est annulée, et ses offres en attente refusées | `60d` |
| `BAHI27_PAIEMENT_MODE` | `inactif` ou `stripe` (`simulation` refusé hors `dev`). En `stripe`, `BAHI27_STRIPE_CLE_SECRETE` et `BAHI27_STRIPE_SECRET_WEBHOOK` sont obligatoires ; une clé live exige `BAHI27_STRIPE_LIVE=true`. Voir `docs/paiement.md` | `inactif` |
| `BAHI27_ANTIVIRUS_MODE` | `clamav` (chaque photo et chaque document est analysé avant d'être stocké : infecté → 400, clamd injoignable → 503) ou `inactif`. Toute autre valeur est refusée au démarrage | `inactif` (le compose d'exemple met `clamav`) |
| `BAHI27_CLAMAV_HOTE` / `BAHI27_CLAMAV_PORT` | adresse de clamd, hôte obligatoire en mode `clamav` | aucun / `3310` |
| `LOGGING_STRUCTURED_FORMAT_CONSOLE` | `ecs` : journaux en JSON (Elastic Common Schema) ; vide : texte | vide (le compose d'exemple met `ecs`) |

- Les e-mails partent en tâche de fond : une panne SMTP n'échoue jamais une action. Elle
  est journalisée sans l'adresse ni le lien. Les liens pointent vers la première
  origine de `BAHI27_ORIGINES_AUTORISEES`.
- Le serveur doit pouvoir joindre `https://recherche-entreprises.api.gouv.fr` et, en mode
  `stripe`, `https://api.stripe.com` en sortie.

## Tâches planifiées

Elles tournent dans l'application. Chacune prend un bail dans la table `verrou_tache` :
à plusieurs instances, une seule l'exécute par période.

| Tâche | Période | Effet |
| --- | --- | --- |
| Expiration des offres | 10 min | offres en attente échues → EXPIREE |
| Expiration des demandes | 1 h | demandes publiées périmées → ANNULEE, offres en attente refusées |
| Nettoyage des jetons | 1 h | jetons de session périmés effacés |
| Purge des documents | 1 h | documents des artisans effacés 7 jours après la décision |
| Conservation des IP | 1 jour | adresses IP du journal d'audit oubliées après 90 jours |
| Fichiers orphelins | 1 jour | fichiers de plus de 24 h qu'aucune ligne ne référence, effacés |

## Plusieurs instances de l'application

Une instance suffit au démarrage. Pour en lancer plusieurs derrière Caddy :

- **Tâches planifiées** : rien à faire, le verrou en base les répartit.
- **Fichiers** : ils sont sur le disque local de l'instance. Toutes les instances
  doivent monter le **même** volume partagé (NFS ou équivalent). Sinon, une photo
  envoyée à l'une est introuvable pour l'autre. Un stockage objet demanderait une
  nouvelle implémentation du port `FileStorage`.
- **Limitation de débit** : les compteurs sont en mémoire, propres à chaque instance, et
  repartent de zéro au redémarrage. À N instances, un client peut donc envoyer jusqu'à
  N fois la limite. Trois options, de la plus simple à la plus complète :
  1. affinité par adresse IP au reverse proxy (`lb_policy ip_hash` dans Caddy) : chaque
     client parle toujours à la même instance, les limites restent justes ;
  2. diviser les limites de `bahi27.limites.*` par N ;
  3. une implémentation partagée du port `LimiteurDebit` (en base ou dans Redis), à
     proposer et à faire valider avant tout ajout de dépendance.

## Installation sans Docker

1. PostgreSQL 17 : base vide et compte dédié, non exposés sur Internet.
2. Dossier des fichiers : créé, accessible en écriture au seul compte système de
   l'application. Son sous-dossier `documents-verification` ne doit **jamais** être
   servi par le proxy.
3. Application (Java 21 ou plus récent) : `mvn -DskipTests -pl app -am package`, puis
   `java -jar app/target/app-0.0.1-SNAPSHOT.jar`, sans profil ou avec `prod`.
4. Contrôle : `curl http://localhost:8080/actuator/health` répond `{"status":"UP"}`.
5. Site : `cd front && npm ci && npm run build` (Node.js 24), puis copier `front/dist`
   dans le dossier servi par le proxy.
6. Reverse proxy en dernier. `docs/Caddyfile.exemple` est une configuration Caddy 2
   complète pour ce cas.

Ce que tout reverse proxy doit faire :

- Servir HTTPS seulement et rediriger HTTP vers HTTPS.
- Servir le site et `/api` sous la **même origine**.
- Transmettre `X-Forwarded-For` et `X-Forwarded-Proto`. L'application ne les croit que
  s'ils viennent d'une adresse privée ou locale.
- Transmettre `/api/*` seulement : `/actuator` ne doit pas sortir. Le corps du webhook
  Stripe doit passer sans modification.
- Pour toute autre adresse, servir le fichier du site s'il existe, sinon `index.html`. Un
  fichier absent de `/assets/` répond 404.
- Poser les en-têtes de sécurité de l'exemple, surtout `Content-Security-Policy`, sur les
  fichiers du site.
- `Cache-Control: no-cache` pour `index.html`, un an pour `/assets/*`.
- Limiter la taille des envois à 6 Mo.

## Limites connues

- Limitation de débit en mémoire, par instance (voir « Plusieurs instances »).
- Fichiers sur disque local : un volume partagé est nécessaire à plusieurs instances.
- Aucun versement automatique aux artisans (`docs/paiement.md`).
- Les métriques sont en JSON, réservées à l'ADMIN. Le format Prometheus est une
  proposition non appliquée (`docs/surveillance.md`).
