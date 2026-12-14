# Rapport de la phase 11 : paiement

Branche `phase-11` (depuis `phase-10`). Le travail est sur une seule branche de tâche,
`feature/payment-sequestre`, fusionnée en `--no-ff`.

## Fait

- **Domaine** (`domain/payment`).
  - Port `Paiement` : ouvrir une session, rembourser, lire un événement signé.
  - `PaiementMission` (un par mission) : EN_ATTENTE → PAYE → LIBERE, ou REMBOURSE, avec
    un drapeau de litige.
  - `EvenementPaiement` pour l'idempotence. Migration V19.
- **Application.**
  - `SequestreService` : payer, consulter, confirmer la fin, exiger le paiement avant le
    démarrage.
  - `RemboursementPaiements` : remboursement après toute annulation (client, artisan,
    administrateur).
  - `ReceptionEvenementsPaiement` : webhooks idempotents.
  - `AdministrationPaiementsService` : lister, verser, rembourser, avec journal d'audit
    (`PAIEMENT_LIBERE`, `PAIEMENT_REMBOURSE`).
  - Les services de mission reçoivent ces règles par `ReglesPaiement`. La dépendance de
    `mission` vers `request` est inchangée.
- **Adaptateurs.**
  - `PaiementStripe` : Checkout hébergé et remboursements, appelés en HTTP sans
    bibliothèque, avec des clés d'idempotence.
  - `SignatureStripe` : HMAC-SHA256, tolérance de 5 minutes, comparaison en temps
    constant.
  - `PaiementSimule` (profil `dev` seulement) et `PaiementInactif` (défaut).
  - Une clé live est refusée sans `BAHI27_STRIPE_LIVE=true`.
- **Web.**
  - Endpoints client, artisan et administration.
  - Webhook `POST /api/paiements/webhook`.
  - Une panne du prestataire donne 503, avec un message clair.
- **Site.**
  - Bloc « Paiement » dans le détail de mission : « Payer » côté client, état pour
    l'artisan, « Confirmer la fin et verser le paiement ».
  - Relecture automatique au retour de Stripe.
  - Page « Mes paiements » de l'artisan.
  - Tableau de bord admin « Paiements », filtré par statut et par litige.
- **Documentation.**
  - `docs/paiement.md` : modes, variables, étapes humaines (Stripe en test puis en live,
    versement aux artisans, validation juridique et fiscale).
  - README et `docs/mise-en-production.md`.

## Vérifications

- Build complet `mvn -q clean verify` (JaCoCo 80/70, ArchUnit, Spotless) : EXIT=0,
  1151 tests, 0 échec.
- Module `app` :
  - PaiementIntegrationTest 7/7, contre un faux Stripe HTTP local ;
  - PaiementStripeTest 5/5, SignatureStripeTest 3/3, PaiementConfigurationTest 3/3.
- Cas couverts :
  - 401, 403, 404 (paiement d'autrui), 400 (pagination à 51) ;
  - webhook avec signature valide, fausse ou expirée ;
  - rejeu idempotent ;
  - remboursement à l'annulation ;
  - non-fuite (aucune référence Stripe vue par le client ou l'artisan, champs verrouillés
    par `PaiementReponsesTest`).
- Les cas « jeton expiré, révoqué, compte désactivé » des nouvelles routes sont couverts
  par les tests qui découvrent les routes automatiquement.
- Front : lint et typecheck OK. Vitest : 113/113, dont 7 nouveaux.
- Playwright avec axe : 46/46, dont 3 nouveaux : paiement, confirmation de fin, page
  admin.
- Lancement réel : jar en profil `dev` (mode `simulation`) sur PostgreSQL 17. V19 est
  appliquée, `/actuator/health` répond UP, et le parcours E2E complet tourne contre lui.

## Écarts

- **Une route publique nouvelle**, le webhook. Elle est exigée par la consigne
  (« webhooks signés »), et la signature l'authentifie.
- **Paiement juste après l'acceptation**, pas dans l'acceptation : le détail de mission
  propose « Payer », et le démarrage l'exige. L'acceptation reste inchangée.
- **Aucun virement automatique à l'artisan** : « versé » veut dire « dû ». Stripe Connect
  ou un virement manuel est une décision humaine (`docs/paiement.md`).
- **Mode `inactif` par défaut** : un déploiement existant ne demande aucun paiement tant
  que `BAHI27_PAIEMENT_MODE=stripe` n'est pas posé.
- **Une seule branche de tâche**, comme en phase 10 : les cinq tâches touchent les mêmes
  services de mission.
- **Case 1 de PLAN cochée dans un commit séparé** (65bd6a7), oubliée dans le commit qui
  terminait la tâche.
- **Builds intermédiaires** des modules `application` et `web` lancés sans les tests JPA
  de `persistence` (`-Dtest='!*JpaTest,!MigrationFlywayTest'`), pour gagner du temps.
  Les builds complets les ont tous exécutés.

## Reste à faire (humain)

Tout `docs/paiement.md` :

- compte Stripe, clé restreinte, webhook ;
- recette en mode test ;
- choix du versement aux artisans ;
- validation juridique, fiscale et des CGU ;
- commission ;
- passage en live.
