# Phase 13 : Stripe Connect (versement aux artisans)

Branche `phase-13`, depuis `main` (tag `phase-12-terminee`).

## Objectif

Verser réellement l'argent aux artisans.

- **Comptes Express**, avec des paiements et des transferts séparés. Le client paie la
  plateforme. À la fin confirmée de la mission, la plateforme transfère à l'artisan le
  montant moins la commission. Chaque transfert cite la charge d'origine
  (`source_transaction`).
- **Aucune donnée d'identité ni bancaire chez nous** : seulement l'identifiant du compte
  Stripe de l'artisan et son état.

## Tâches

1. **Domaine et base**
   - **Migration V22** :
     - `compte_versement` : un par profil artisan ; identifiant Stripe, état, dates ;
     - `transfert_artisan` : un par mission et un par paiement, garantis par des
       contraintes d'unicité ; montant brut, commission, montant net, statut,
       identifiant Stripe, tentatives, dernière erreur, dates.
   - **Calcul de la commission** en centimes, avec des entiers.
   - **Port `Paiement` étendu** : créer le compte, lien d'onboarding, état du compte,
     transférer, annuler un transfert.
2. **Application**
   - Onboarding de l'artisan.
   - Création du transfert à la libération, dans la même transaction.
   - Tentative du transfert hors transaction, puis nouvelle tentative planifiée.
   - Annulation d'un transfert et remboursement avant transfert.
   - Événements du webhook.
   - Journal d'audit de chaque action d'argent.
3. **Adaptateurs et configuration**
   - Stripe par HTTP : `accounts`, `account_links`, `payment_intents`, `transfers`,
     `transfers/{id}/reversals`.
   - Simulation et inactif.
   - Lecture des nouveaux événements.
   - Commission configurable.
   - Second secret de webhook, pour Connect.
   - Tâche planifiée de relance, sous verrou.
4. **Web** : endpoints artisan et admin, réponses des paiements enrichies, tests complets.
5. **Site** : page « Mes versements » de l'artisan (état du compte, bouton « Recevoir
   mes paiements », page de retour, historique) ; message dans le bloc de paiement de la
   mission ; page admin « Versements » (comptes liés, transferts, échecs, relance,
   annulation). Vitest, Playwright et axe.
6. **Documentation et fin de phase** :
   - `docs/paiement.md` ;
   - `docs/configuration.md` ;
   - `docs/decisions/` ;
   - `docs/mise-en-production.md` ;
   - README ;
   - rapport.

## États

**Compte de versement** :

| État | Règle |
| --- | --- |
| `EN_ATTENTE` | compte créé, informations pas encore fournies (`details_submitted` faux) |
| `ACTIF` | capacité `transfers` à `active` : l'artisan peut recevoir des transferts |
| `RESTREINT` | informations fournies, mais transferts pas ou plus actifs (vérification en cours, document manquant, compte bloqué) |

**Transfert** :

| Statut | Sens |
| --- | --- |
| `EN_ATTENTE_COMPTE` | fonds libérés, mais le compte de l'artisan n'est pas actif |
| `EN_COURS` | appel à Stripe réservé par une instance |
| `A_RELANCER` | l'appel a échoué : nouvelle tentative planifiée |
| `EFFECTUE` | transfert créé chez Stripe |
| `ANNULE` | transfert annulé chez Stripe, ou paiement remboursé avant transfert |

## Décisions prises

Chacune est détaillée dans `docs/decisions/`.

1. **Stripe par son API HTTP, sans SDK.** La consigne dit le SDK « déjà présent » ; il
   ne l'est pas : la phase 11 appelle Stripe par HTTP. On garde ce choix, sans nouvelle
   dépendance.
2. **Commission en pourcentage entier.**
   - Variable : `BAHI27_COMMISSION_POURCENTAGE`, de 0 à 99, 10 par défaut.
   - Calcul : `commission = brut × pourcentage / 100` en division entière, donc
     **arrondie au centime inférieur**, au profit de l'artisan.
   - `net = brut − commission`. Le net est toujours d'au moins 1 centime.
   - Les frais Stripe restent à la charge de la plateforme.
3. **Compte Express** créé avec `country=FR` et la seule capacité `transfers`. Aucun
   e-mail ni nom n'est envoyé : l'artisan les saisit chez Stripe.
4. **URLs de retour et de rafraîchissement de l'onboarding** dérivées de l'adresse du
   site (première origine de `BAHI27_ORIGINES_AUTORISEES`, comme les liens des e-mails) :
   `<site>/artisan/versements?retour=1` et `?rafraichir=1`. Aucune variable de plus :
   c'est l'option la plus simple et la plus sûre.
5. **`source_transaction`** : l'adaptateur lit la `latest_charge` du PaymentIntent juste
   avant le transfert. Le domaine ne connaît que la référence du paiement.
6. **Clé d'idempotence**, stable entre les tentatives :
   - compte : `compte-versement-<profil>` ;
   - transfert : `transfert-<id>` ;
   - annulation : `annulation-transfert-<id>`.

   Un transfert créé mais pas enregistré (panne entre l'appel et la sauvegarde) est
   rattrapé par l'événement `transfer.created`, qui porte notre identifiant en
   métadonnée.
7. **Réservation avant l'appel.** Un transfert passe à `EN_COURS` (verrou optimiste) avant
   l'appel à Stripe. Un remboursement est refusé pendant `EN_COURS` et après `EFFECTUE`.
8. **Relance** : tâche planifiée toutes les 15 minutes, sous verrou en base. Elle
   reprend :
   - les `A_RELANCER` qui ont moins de 20 tentatives ;
   - les `EN_ATTENTE_COMPTE` dont le compte est devenu actif ;
   - les `EN_COURS` bloqués depuis plus de 10 minutes.

   Au-delà de 20 tentatives, seul l'administrateur relance, et sa relance remet le
   compteur à zéro.
9. **Après transfert**, aucun remboursement automatique. L'administrateur annule le
   transfert (action « Annuler le versement », par le port), puis rembourse. Si Stripe
   refuse l'annulation (l'artisan a déjà retiré les fonds), il traite le cas à la main,
   comme le décrit `docs/paiement.md`.
10. **Webhooks** : une seule URL, et deux secrets acceptés.
    - `BAHI27_STRIPE_SECRET_WEBHOOK` : événements de la plateforme.
    - `BAHI27_STRIPE_SECRET_WEBHOOK_CONNECT` (facultatif) : événements des comptes
      connectés, dont `account.updated`.

    Tous les `charge.dispute.*` signalent le litige (la première date est gardée).
    `charge.refunded` sur un paiement versé le marque remboursé.
11. **Le client voit** l'état du versement et si le compte de l'artisan est actif, sans
    commission ni identifiant. **L'artisan voit** brut, commission et net.
12. **Création du lien d'onboarding** protégée par la limite générale (120 requêtes par
    minute et par compte). Elle exige un profil artisan vérifié, sinon 403.
13. **Simulation (profil `dev`)** : compte créé tout de suite et actif, lien qui renvoie
    directement à la page de retour, transfert accepté. C'est ce qu'utilise Playwright.

## Critères de fin

- `mvn -q clean verify` vert : JaCoCo 80/70, ArchUnit, Spotless.
- Côté site : lint, typecheck, Vitest, Playwright et axe verts.
- Parcours Playwright : l'artisan active son compte, le client paie, la mission se
  termine, le transfert est visible.
- Un test vérifie qu'un artisan ne voit ni ne déclenche le transfert d'un autre.
- Aucun appel réseau réel dans les tests.
- Lancement réel en `dev`.
- PLAN.md et docs à jour ; rapport `docs/rapports/phase-13.md`.
