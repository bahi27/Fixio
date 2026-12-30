# Mise en production de Coup de Pro

Écrit pour la personne qui installe et exploite Coup de Pro. La voie recommandée est un serveur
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

- [ ] Enregistrement `A` (et `AAAA` en IPv6) du domaine et de `www.<domaine>` vers l'adresse du serveur
      (Caddy renvoie `www` vers le domaine).
- [ ] Attendre la propagation : `dig +short exemple.fr` doit rendre l'adresse du
      serveur. Caddy ne peut obtenir le certificat qu'à cette condition.

### 4. E-mails

- [ ] Chez le fournisseur : domaine d'expédition authentifié (SPF, DKIM, DMARC).
      Relever l'hôte, le port, l'utilisateur et le mot de passe SMTP.

### 5. Code et secrets

```sh
sudo mkdir -p /opt/bahi27 && sudo chown "$USER" /opt/bahi27 && cd /opt/bahi27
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

Créer `/opt/bahi27/sauvegarde.env` (`chmod 600`) :

```
PGHOST=postgres
PGUSER=<POSTGRES_USER>
PGPASSWORD=<POSTGRES_PASSWORD>
PGDATABASE=<POSTGRES_DB>
BAHI27_FICHIERS=/fichiers
BAHI27_SAUVEGARDE_JOURS=14
```

Tâche cron quotidienne (`crontab -e`) :

```
15 3 * * * docker run --rm --network bahi27_default --env-file /opt/bahi27/sauvegarde.env -v bahi27_fichiers:/fichiers:ro -v /opt/bahi27/deploiement:/scripts:ro -v /var/backups/bahi27:/sauvegardes postgres:17-alpine sh /scripts/sauvegarde.sh /sauvegardes
```

- Chaque nuit :
  - la base (`bahi27-<date>.dump`) ;
  - les fichiers (`fichiers-<date>.tar.gz`) ;
  - leurs empreintes (`bahi27-<date>.sha256`).
- Les fichiers sont lisibles par root seulement, et gardés 14 jours sur place.
- [ ] **Copie hors du serveur, chiffrée.** Choisir l'outil, par exemple `restic` vers un
      stockage objet, ou `age`/`gpg` puis `rclone`. Les sauvegardes contiennent des
      données personnelles et les documents d'identité des artisans. Durée de
      conservation à fixer avec le juriste (par exemple 30 jours).
- [ ] Alerte si aucune sauvegarde de moins de 26 heures (voir « Surveillance »).

### 9. Restauration, testée pour de vrai

Une sauvegarde jamais restaurée ne compte pas. À faire avant l'ouverture, puis chaque
trimestre, sur une autre machine ou dans une base séparée :

```sh
# Base vide à côté de la vraie, et volume de fichiers vide
docker compose -f docker-compose.prod.yml exec postgres createdb -U <POSTGRES_USER> essai_restauration
docker volume create bahi27_essai_fichiers
docker run --rm --network bahi27_default --env-file /opt/bahi27/sauvegarde.env \
  -e PGDATABASE=essai_restauration -e BAHI27_RESTAURATION_CONFIRMEE=oui \
  -v bahi27_essai_fichiers:/fichiers -v /opt/bahi27/deploiement:/scripts:ro \
  -v /var/backups/bahi27:/sauvegardes:ro postgres:17-alpine \
  sh /scripts/restauration.sh /sauvegardes/bahi27-<date>.dump
```

- Comparer le nombre de lignes des tables entre les deux bases, puis supprimer la base et
  le volume d'essai.
- Le script vérifie les empreintes avant de toucher à quoi que ce soit, et refuse de
  tourner sans `BAHI27_RESTAURATION_CONFIRMEE=oui`.
- **Restauration réelle** :
  1. arrêter `app` ;
  2. lancer la même commande sur la vraie base (`PGDATABASE` de `sauvegarde.env`) et sur
     le volume `bahi27_fichiers` ;
  3. redémarrer `app`.
- Essai fait le 2026-12-14 :
  - sauvegarde d'une installation complète, puis restauration dans une base et un volume
    neufs ;
  - les 22 tables ont le même nombre de lignes ;
  - l'empreinte de l'ensemble des fichiers est identique ;
  - sans confirmation, le script refuse (code 2).

### 10. Surveillance et alertes

- [ ] Choisir l'outil (service de supervision externe, Grafana, alertes de l'hébergeur),
      puis mettre en place les alertes de la partie « Surveillance » : site, base, erreurs
      5xx, disque, sauvegardes, certificat, antivirus, remboursements à relancer.
- [ ] Journaux : `docker compose logs`, au format JSON (ECS) sur `app`. Prévoir leur
      collecte et leur rotation (pilote `local` ou `json-file` avec `max-size`).
- [ ] Activer `pg_stat_statements` et en faire une revue mensuelle
      (`docs/decisions/007-index-mesures.md`).

### 11. Validation juridique

- [ ] Faire valider les textes, pas encore relus par un juriste (CGU, confidentialité, mentions légales,
      `front/src/textes/legaux.ts`). Ils supposent un éditeur
      particulier non professionnel : si cela change, y mettre son nom, son adresse et son SIREN.
- [ ] Confirmer les durées de conservation :
  - adresses IP du journal d'audit : 90 jours ;
  - documents des artisans : 7 jours après la décision ;
  - invitation d'un artisan restée sans réponse : 7 jours ;
  - demandes inactives annulées : 60 jours ;
  - sauvegardes.
- [ ] Registre des traitements, liste des sous-traitants (hébergeur, SMTP, Stripe,
      stockage des sauvegardes).

### 12. Paiement en ligne et versement aux artisans (plus tard)

D'ici là, garder `BAHI27_PAIEMENT_MODE=inactif`. Le détail de chaque point est dans
`docs/paiement.md`.

En **mode test**, sur une installation de recette accessible en HTTPS :

- [ ] Créer le compte Stripe au nom de la société, puis **activer Connect** dans le
      tableau de bord : remplir le profil de la plateforme (comptes créés avec l'API v2,
      tableau de bord Express), renseigner le nom et le logo que verront les artisans.
- [ ] **Déclarer les deux webhooks** vers `https://<domaine>/api/paiements/webhook` : un
      pour « Votre compte », un pour « Comptes connectés ».
- [ ] Poser les clés et les deux secrets dans `prod.env`, choisir
      `BAHI27_COMMISSION_POURCENTAGE`, mettre `BAHI27_PAIEMENT_MODE=stripe`, redémarrer.
- [ ] Faire toute la recette de `docs/paiement.md`. Premier point : vérifier que Stripe
      accepte de créer le compte d'un artisan.
- [ ] Obtenir la validation du juriste et de l'expert-comptable.

**Passage du mode test au mode live** :

- [ ] **Partir d'une base qui n'a jamais servi à la recette.** Un compte d'artisan créé en
      mode test (`acct_…`) n'existe pas en live : son versement échouerait toujours.
- [ ] Activer le compte Stripe live et Connect en live.
- [ ] Recréer en live la clé et les **deux** webhooks, remplacer les trois secrets, mettre
      `BAHI27_STRIPE_LIVE=true`, redémarrer.
- [ ] **Tester avec un vrai petit paiement** (quelques euros), avec un artisan réel et
      d'accord :
      1. il active son compte ;
      2. un client paie, la mission se termine, le client confirme ;
      3. le versement apparaît « Versé » dans Administration → Paiements → Versements, et dans Stripe ;
      4. annuler ce versement puis rembourser le client, et vérifier les deux dans Stripe.
- [ ] Mettre en place les alertes de versement (voir « Surveillance »).

### 13. Ouverture

- [ ] Dernière sauvegarde et restauration d'essai réussies, alertes actives, textes
      validés.

## Surveillance

### Journaux

- Par défaut, une ligne de texte par événement : date ISO 8601, fil, niveau, classe,
  message.
- **En production, choisir le JSON** avec `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`. Le
  format est Elastic Common Schema, intégré à Spring Boot, sans dépendance. Chaque ligne
  est un objet JSON : `@timestamp`, `log.level`, `log.logger`, `message`, `process`,
  `service.version`.
- Les journaux partent sur la sortie standard. L'hébergeur ou Docker les collecte
  (`docker compose logs`, ou un pilote de journalisation vers la plateforme choisie).
- Ce qui n'y figure jamais :
  - mots de passe, adresse e-mail complète et jetons, vérifiés par
    `JournauxSansDonneesSensiblesTest` ;
  - motifs libres, journalisés « motif fourni ».

### Santé

| Adresse | Accès | Sens |
| --- | --- | --- |
| `/actuator/health` | public, sans détail | `UP` si l'application et la base répondent |
| `/actuator/health/liveness` | public | le processus tourne : sinon, redémarrer le conteneur |
| `/actuator/health/readiness` | public | prête à recevoir du trafic (la base répond) : sinon, ne plus lui envoyer de requêtes |

L'image Docker du serveur ne contient pas `curl` (image distroless). La sonde de santé
se fait donc depuis l'extérieur du conteneur : reverse proxy, orchestrateur, ou service
de surveillance via le domaine public si le reverse proxy expose `/actuator/health`.
L'exemple Caddy ne le fait pas.

### Métriques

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

### Alertes à mettre en place

| Alerte | Condition | Gravité | Réaction |
| --- | --- | --- | --- |
| Site injoignable | `/actuator/health` ≠ 200 pendant 2 minutes | critique | journaux du serveur, base, disque |
| Base indisponible | `/actuator/health/readiness` ≠ 200 | critique | état de PostgreSQL, connexions |
| Erreurs serveur | plus de 1 % de réponses 5xx sur 5 minutes (`http.server.requests`, `outcome=SERVER_ERROR`) | haute | journaux `ERROR` de `GlobalExceptionHandler` |
| Paiement en panne | journaux « Prestataire de paiement indisponible » répétés | haute | statut de Stripe, clés |
| Remboursement à relancer | journal « Remboursement du paiement … a relancer » | haute | relancer depuis Administration → Paiements |
| Versement en échec | journal « Versement … a relancer » plus de 4 fois en une heure, ou versement à 20 tentatives | haute | Administration → Paiements → Versements : dernière erreur, puis « Relancer » |
| Antivirus en panne | journaux « Analyse antivirus impossible » | haute | conteneur `clamav`, mise à jour des signatures |
| Disque | moins de 15 % libre sur le volume des fichiers ou de la base | haute | purge, agrandissement |
| Pool de connexions saturé | `hikaricp.connections.pending` > 0 pendant 5 minutes | moyenne | requêtes lentes (`pg_stat_statements`) |
| Abus | rafales de journaux « Limite de debit … atteinte » | moyenne | adresse IP, blocage au reverse proxy |
| Sauvegarde | aucune sauvegarde de moins de 26 h | critique | `deploiement/sauvegarde.sh`, espace disque |
| Certificat | expiration dans moins de 14 jours | haute | renouvellement de Caddy, DNS |

Les tâches planifiées prennent un bail dans la table `verrou_tache` : la colonne `instance` dit quelle
instance a travaillé, et `jusqua` quand une autre pourra prendre la suite.

## Mise à jour d'une version

1. Lire les changements (`git log <tag actuel>..<nouveau tag>`) : migrations, nouvelles variables.
2. Faire une sauvegarde à la main (commande de l'étape 8).
3. `git fetch && git checkout <nouveau tag>`
4. `docker compose -f docker-compose.prod.yml --env-file prod.env up -d --build`
5. Contrôles de l'étape 7.

Les migrations ne sont jamais modifiées une fois publiées. Un retour en arrière de code
après une migration demande de restaurer la sauvegarde faite avant la mise à jour.

## Variables d'environnement

La liste complète est dans `docs/configuration.md`. S'il manque une variable obligatoire,
l'application s'arrête et la nomme. Le compose d'exemple les remplit à partir de
`prod.env`.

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
| Reprise des versements | 15 min | versements échoués, comptes devenus actifs, envois interrompus : nouvelle tentative |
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
6. Reverse proxy en dernier. `deploiement/Caddyfile.sans-docker.exemple` est une configuration Caddy 2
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
- Versements aux artisans établis en France seulement, en euros (`docs/paiement.md`).
- Les métriques sont en JSON, réservées à l'ADMIN. Le format Prometheus est une
  proposition non appliquée (voir « Surveillance »).
