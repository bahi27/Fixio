# Rapport final : phases 8 à 12

Rédigé le 2026-12-14, au terme des phases 8 à 12 menées d'affilée en autonomie.

- **Branches** : `phase-8` à `phase-12`, chacune créée depuis la précédente ; `phase-8`
  depuis `main` au tag `phase-7-terminee`.
- **Ce qui reste au propriétaire** : `main` et les tags n'ont pas été touchés. Les
  fusions dans `main` et les tags `phase-8-terminee` à `phase-12-terminee` lui
  reviennent.
- **Rapports détaillés** : `docs/rapports/phase-8.md` à `phase-12.md`.

## Ce qui est fait

| Phase | Contenu | Vérification de fin |
| --- | --- | --- |
| 8, comptes et RGPD | port `Courriel` : SMTP en tâche de fond, journal en `dev`, inactif ; confirmation d'adresse ; mot de passe oublié (lien haché, usage unique, 1 h, mêmes réponses) ; e-mails d'offre et d'acceptation ; limites de débit ; export JSON et suppression du compte par anonymisation ; pages CGU, confidentialité et mentions légales en textes MODÈLES ; conservation des IP du journal avec purge, motifs jamais en clair | build complet vert, Playwright et axe verts |
| 9, refonte visuelle | style « petites annonces » : accent #1B3F8B, en-tête fixe, cartes, icônes SVG en ligne, accessibilité conservée ; captures avant/après dans `docs/captures/` | idem |
| 10, confiance et échanges | avis 1 à 5 (un par mission, modération, moyenne sur les offres) ; messagerie par mission (texte seul, débit limité, signalement, coordonnées refusées) ; notifications dans le site et par e-mail, avec préférences | build complet vert, Vitest 106, Playwright 43 |
| 11, paiement | port `Paiement` ; Stripe Checkout en mode test sans bibliothèque ; simulation en `dev` ; séquestre (payé → versé à la fin confirmée, remboursé à l'annulation) ; webhooks signés et idempotents ; écrans client et artisan, tableau de bord admin des paiements et litiges ; `docs/paiement.md` | 1151 tests, Vitest 113, Playwright 46 |
| 12, exploitation | images Docker sans root ; compose de développement et de production avec Caddy (HTTPS automatique) ; tâches planifiées sûres à plusieurs instances (verrou en base) ; expiration des demandes ; fichiers orphelins ; antivirus ClamAV derrière un port ; santé, métriques protégées, journaux JSON, alertes documentées ; index mesurés et améliorés ; sauvegarde et restauration testées ; `docs/mise-en-production.md` complet | 1176 tests, Vitest 113, Playwright 46, aller-retour de sauvegarde identique, pile de production essayée en local |

**État au moment de ce rapport** :

- `mvn -q clean verify` : EXIT=0, 1176 tests, 0 échec, avec JaCoCo 80/70, ArchUnit et
  Spotless ;
- lint, typecheck et Vitest (113) verts ;
- Playwright et axe (46) verts contre un lancement réel en `dev` sur PostgreSQL 17,
  migrations 1 à 21 appliquées.

## Ce qui reste (code)

- **Versement réel aux artisans.** Le paiement s'arrête à « dû à l'artisan » : il faut
  choisir entre Stripe Connect et un virement manuel (`docs/paiement.md`), puis
  développer.
- **Commission, factures, TVA** : aucun code tant que ce n'est pas décidé.
- **Notification à l'expiration d'une demande** : il faut un nouveau type, donc une
  migration de la contrainte V18 et le site.
- **Limiteur de débit partagé**, nécessaire seulement à plusieurs instances. Trois
  options sont documentées ; la troisième (en base ou Redis) demande une proposition.
- **Stockage de fichiers partagé ou objet**, nécessaire seulement à plusieurs instances.
- **Prometheus** : proposé, pas ajouté (voir « Paquets »).
- **Accueil d'un visiteur sans les dernières demandes** : il faudrait une route publique,
  à décider (phase 9).
- **Messagerie** : pas de temps réel ni d'historique paginé dans le site (phase 10).
- **Phase 5** : restent ouvertes la revue de sécurité, les accents du catalogue, la
  modification du compte dans le site, la rotation des jetons, les quotas exacts sous
  concurrence, la première photo dans les listes, l'arrêt propre de la JVM de test et
  le déploiement sur un vrai serveur.

## Écarts

- **Une seule branche de tâche par phase** (phases 8, 9, 10, 11 et 12), au lieu d'une par
  tâche. Les tâches d'une même phase touchaient les mêmes services. C'est noté dans
  chaque rapport et dans PLAN.
- **Routes publiques nouvelles** :
  - les liens reçus par e-mail (phase 8) ;
  - les pages légales (phase 8) ;
  - le webhook Stripe `POST /api/paiements/webhook` (phase 11).
  Les trois sont exigés par la consigne, et le webhook est authentifié par sa signature.
- **Nouvelles interfaces** `Courriel`, `Paiement` et `Antivirus` : toutes demandées par
  la consigne. `ReglesPaiement` est une classe, pas une interface.
- **Coordonnées refusées dans les messages pendant toute la mission**, pas seulement
  « avant acceptation » : une mission n'existe qu'après l'acceptation (phase 10).
- **Paiement juste après l'acceptation**, pas dans l'acceptation. Il est exigé avant le
  démarrage (phase 11).
- **Cases de PLAN cochées dans un commit séparé** : phase 11 (tâche 1) et phase 12
  (tâche 1).
- **Préfixe `perf`** (commit c1f79aa), hors de la liste autorisée. Non corrigé :
  l'historique ne se réécrit pas.
- **Builds intermédiaires** des modules `application`, `web` et `app` sans les tests
  JPA, pour gagner du temps. Les builds complets les ont tous exécutés avant chaque
  fusion.
- **AGENTS.md n'a pas de section « Maintenabilité »**, contrairement à ce qu'annonçait la
  consigne. Les règles existantes ont été suivies.

## Paquets ajoutés, avec licence

| Paquet | Où | Licence | Raison |
| --- | --- | --- | --- |
| `spring-boot-starter-mail` 4.1.1, qui apporte `jakarta.mail-api` 2.1.5 et `angus-mail` 2.0.5 | `app` (phase 8) | Apache 2.0 (starter) ; EPL-2.0 / GPL-2.0 avec Classpath Exception / EDL pour Jakarta Mail, utilisé sous EPL-2.0 | envoi SMTP |

Aucun autre paquet Maven ou npm. Stripe et ClamAV sont appelés par leur protocole
(HTTP, TCP), sans bibliothèque.

**Images de conteneur** (non embarquées dans le code, tags vérifiés le 2026-12-14) :

| Image | Rôle | Licence |
| --- | --- | --- |
| `maven:3.9-eclipse-temurin-21` | construction du serveur | Apache 2.0 (Maven) ; GPL-2.0 avec Classpath Exception (OpenJDK) |
| `gcr.io/distroless/java21-debian12:nonroot` | exécution du serveur | Apache 2.0 (distroless) ; paquets Debian et OpenJDK sous leurs licences |
| `node:24-alpine` | construction du site | MIT (Node.js) |
| `nginxinc/nginx-unprivileged:1.28-alpine` | site | BSD-2-Clause (nginx) |
| `caddy:2-alpine` | reverse proxy | Apache 2.0 |
| `postgres:17-alpine` | base | PostgreSQL License |
| `clamav/clamav:1.4` | antivirus | **GPL-2.0** |

**ClamAV** est sous GPL-2.0. Il tourne comme un programme séparé, interrogé par le
réseau ; aucune de ses bibliothèques n'est liée au code de Fixio. La règle des licences
de AGENTS.md vise les librairies : ce cas reste à confirmer par le propriétaire. Aucune
licence AGPL n'est utilisée.

**Proposition non appliquée** : `io.micrometer:micrometer-registry-prometheus` (Apache
2.0, version gérée par Spring Boot), dans le module `app`, pour exposer les métriques
au format Prometheus.

## Risques

- **Paiement** : séquestre sur le compte de la plateforme et litiges. Ce sont des
  questions réglementaires (services de paiement, DAC7, TVA) à faire valider avant le
  mode live.
- **Textes légaux** : ce sont des MODÈLES, non validés. Ouvrir le site sans validation
  est un risque juridique.
- **Une seule instance** : les compteurs de débit sont en mémoire, et les fichiers sur le
  disque local. Le passage à plusieurs instances est documenté mais n'a pas été essayé.
- **ClamAV et mémoire** : clamd demande plusieurs Go. Un serveur trop petit le fait
  tomber, et les envois répondent alors 503.
- **La sauvegarde n'existe pas** tant que la tâche cron et la copie hors site ne sont
  pas en place.
- **La procédure n'a pas tourné sur un vrai serveur** : la pile de production a été
  essayée en local (domaine `localhost`, certificat interne de Caddy). Le certificat
  Let's Encrypt réel n'a pas été obtenu.

## Ce que l'humain doit faire à la main

Dans l'ordre. Le détail est dans `docs/mise-en-production.md` et `docs/paiement.md`.

1. **Relire et fusionner** `phase-8` à `phase-12` dans `main`, puis poser les tags.
2. **Hébergement** : serveur Linux en UE, avec la mémoire nécessaire à ClamAV. Clé SSH,
   pare-feu limité à 22, 80 et 443, mises à jour automatiques, Docker Engine et
   Compose.
3. **Domaine** : enregistrements DNS `A` et `AAAA` vers le serveur. Caddy obtient alors
   seul le certificat HTTPS ; il faut l'e-mail ACME.
4. **SMTP** : fournisseur d'e-mails transactionnels, domaine authentifié (SPF, DKIM,
   DMARC), variables `BAHI27_SMTP_*` et `BAHI27_COURRIEL_EXPEDITEUR`.
5. **Secrets** : `prod.env` hors du dépôt, en `chmod 600`, mots de passe générés, copie
   dans un coffre.
6. **Premier démarrage** et contrôles (étapes 6 et 7) : site, connexion ADMIN, e-mail,
   envoi de photo.
7. **Sauvegardes** :
   - tâche cron quotidienne ;
   - copie hors site **chiffrée** (outil à choisir) ;
   - durée de conservation à fixer ;
   - **restauration d'essai** avant l'ouverture, puis chaque trimestre.
8. **Surveillance** : choisir l'outil, poser les alertes de `docs/surveillance.md`,
   collecter et faire tourner les journaux, activer `pg_stat_statements`.
9. **Validation juridique** :
   - CGU, confidentialité, mentions légales (`front/src/textesLegaux.ts`, passages entre
     crochets) ;
   - durées de conservation : IP 90 jours, documents 7 jours, demandes 60 jours,
     sauvegardes ;
   - registre des traitements et sous-traitants.
10. **Stripe en test** : compte, clé restreinte, webhook avec ses 4 événements, recette
    complète (paiement, annulation et remboursement, litige, rejeu).
11. **Décisions sur le paiement** : versement aux artisans (Stripe Connect ou virement
    manuel), commission, factures, TVA, DAC7, à faire valider par un juriste et un
    expert-comptable.
12. **Stripe live** : activation du compte, nouvelles clés et webhook live,
    `BAHI27_STRIPE_LIVE=true`, premier paiement réel de faible montant puis remboursé.
13. **ClamAV** : confirmer que son usage en service séparé convient (licence GPL-2.0).
