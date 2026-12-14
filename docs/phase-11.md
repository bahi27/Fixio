# Phase 11 : paiement

Branche `phase-11`, depuis `phase-10`.

## Objectif

Le client paie la mission juste après l'acceptation. L'argent reste en séquestre chez le
prestataire de paiement jusqu'à la fin de mission confirmée. Une annulation le rembourse.
Aucune donnée de carte ne passe chez nous.

## Tâches

1. **Domaine, base, application.**
   - Port `Paiement` dans `domain/payment` : ouvrir une session de paiement hébergée,
     rembourser, lire un événement signé.
   - Entités `PaiementMission` (une par mission) et `EvenementPaiement` (un par événement
     reçu, pour l'idempotence), avec leurs dépôts. Migration V19.
   - `SequestreService` :
     - payer ;
     - consulter ;
     - confirmer la fin ;
     - exiger le paiement avant le démarrage ;
     - rembourser après une annulation ;
     - recevoir un événement.
   - `AdministrationPaiementsService` : lister, libérer, rembourser, avec journal d'audit.
2. **Adaptateurs.**
   - `PaiementStripe` : API HTTP de Stripe sans bibliothèque, Checkout hébergé, mode
     test. La signature des webhooks est vérifiée en HMAC-SHA256, avec une tolérance de
     5 minutes.
   - `PaiementSimule` : profil `dev` seulement.
   - `PaiementInactif` : par défaut.
   - Faux adaptateur pour les tests de l'application.
3. **Endpoints.**
   - Client : payer, lire le paiement, confirmer la fin.
   - Artisan : paiement d'une mission, liste de ses paiements.
   - Administration : liste filtrée (statut, litige), libérer, rembourser.
   - Webhook `POST /api/paiements/webhook`.
4. **Site.**
   - Bloc « Paiement » dans le détail de mission (client et artisan), avec le bouton
     « Payer » et « Confirmer la fin ».
   - Page « Mes paiements » de l'artisan.
   - Tableau de bord admin des paiements et litiges.
   - Vitest, Playwright, axe.
5. **Documentation et fin de phase.**
   - `docs/paiement.md` : ce que l'humain doit faire.
   - README, rapport, fusion.

## Décisions (option la plus simple et la plus sûre)

- **Statuts.** EN_ATTENTE → PAYE → LIBERE, ou PAYE → REMBOURSE. Un litige ouvert chez
  Stripe (`charge.dispute.created`) pose un drapeau `litige` sur un paiement PAYE. Il
  bloque la libération par le client ; seul l'administrateur tranche.
- **Moment du paiement.** L'acceptation ne change pas. Le détail de la mission propose
  « Payer » tant que le paiement n'est pas reçu. L'artisan ne peut pas commencer
  l'intervention avant (400). Planifier reste possible.
- **Fin confirmée.** Après TERMINEE, le client confirme la fin et l'argent est LIBERE.
  Sans réponse du client, l'administrateur libère ou rembourse depuis le tableau de bord.
- **Versement à l'artisan.** LIBERE veut dire « dû à l'artisan ». Le virement réel
  demande Stripe Connect (comptes des artisans, vérification d'identité) : c'est une
  étape humaine décrite dans `docs/paiement.md`. Aucun virement automatique dans cette
  phase.
- **Annulation.** Une mission annulée (client, artisan ou administrateur) déclenche le
  remboursement intégral si le paiement est PAYE. Si l'appel à Stripe échoue, le paiement
  reste PAYE ; l'administrateur relance le remboursement.
- **Pas de commission.** Le montant payé est le prix de la mission. Les frais et la
  commission sont une décision humaine.
- **Mode de paiement** (`BAHI27_PAIEMENT_MODE`) :
  - `inactif` par défaut : aucun paiement exigé, comportement d'avant la phase 11 ;
    un déploiement existant ne change pas ;
  - `stripe` : clés obligatoires `BAHI27_STRIPE_CLE_SECRETE` et
    `BAHI27_STRIPE_SECRET_WEBHOOK`, sans quoi le démarrage échoue ;
  - `simulation` : refusé hors profil `dev`. Le paiement est accepté sans redirection,
    pour le développement et les tests de bout en bout.
- **Webhook.** C'est la seule route publique nouvelle, exigée par la consigne
  (« Webhooks signés »).
  - Elle est authentifiée par la signature et exemptée de CSRF.
  - Une signature absente, fausse ou trop ancienne donne 400.
  - Un événement déjà reçu donne 200 sans effet (identifiant unique en base).
  - Seuls `checkout.session.completed`, `charge.refunded` et `charge.dispute.created`
    agissent ; les autres sont acceptés et ignorés.
- **Aucune donnée de carte** : Stripe Checkout est hébergé chez Stripe. Seuls les
  identifiants de session et de paiement sont gardés.
- **Montants** en centimes et en euros. Les appels sortants portent une clé
  d'idempotence dérivée de l'identifiant du paiement.

## Critères de fin

- Build complet vert : JaCoCo 80/70, ArchUnit, Spotless.
- Tests d'endpoints :
  - 401, 403, 404 ;
  - jeton expiré ou révoqué, compte désactivé ;
  - non-fuite.
- Webhook : signature valide, invalide et expirée ; rejeu idempotent.
- Lint, typecheck, Vitest, Playwright et axe verts ; lancement réel en `dev`
  (simulation).
- `docs/paiement.md`, README, PLAN et rapport `docs/rapports/phase-11.md` à jour.
