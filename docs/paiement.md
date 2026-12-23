# Paiement et versement aux artisans

Ce document explique le trajet de l'argent, les états, les cas d'erreur, puis les étapes
manuelles. Rien ici n'est un avis juridique : tout ce qui touche au droit, à la fiscalité
et à la conformité est **à faire valider par un juriste ou un expert-comptable**.

Variables : `docs/configuration.md`. Raisons des choix : `docs/decisions/`. Mots affichés sur le site :
`docs/vocabulaire.md` (un **litige** s'y appelle une **contestation**).

## Le trajet de l'argent

Exemple : une mission à 120 €, commission de 10 %.

```
 Client          Coup de Pro                      Stripe                     Artisan
   │                 │                              │                          │
   │                 │<── « Recevoir mes paiements » ──────────────────────────│ 1
   │                 │── crée son compte (v2) ─────>│<── identité et IBAN ─────│
   │                 │<── account.updated, relu ────│                          │
   │── payer ───────>│── page Checkout ────────────>│                          │ 2
   │── carte, 120 € ───────────────────────────────>│ solde de la plateforme   │
   │                 │<── checkout.session… (PAYE) ─│                          │
   │                 │                              │         mission faite    │ 3
   │── confirmer ───>│ LIBERE, transfert prévu      │                          │ 4
   │                 │── transfert de 108 € ───────>│── 108 € ────────────────>│ 5
   │                 │ EFFECTUE, 12 € de commission │                          │
```

1. L'artisan vérifié ouvre son compte de versement. Il peut le faire avant ou après le
   paiement du client.
2. Le client paie après l'acceptation de l'offre. L'argent reste sur le compte Stripe de
   la plateforme.
3. L'intervention ne peut pas commencer sans paiement (400).
4. Le client confirme la fin, ou l'administrateur choisit « Verser à l'artisan ».
5. Coup de Pro transfère le montant moins la commission. Stripe le vire ensuite sur le compte
   bancaire de l'artisan, selon le calendrier du compte Stripe.

**Ce que Coup de Pro garde** : les identifiants Stripe (session, paiement, compte, transfert),
les montants et les états. Jamais de carte, d'IBAN ni de pièce d'identité reçus par
Stripe.

**Ce que Coup de Pro envoie à Stripe** : le prix et le numéro du paiement ; pour le compte de
l'artisan, son adresse e-mail (Stripe l'exige pour la configuration `recipient`) et le numéro
de son profil. La page Confidentialité le dit.

## API Stripe

- **Une seule version**, `ClientStripe.VERSION_API` (`2026-12-16.endive`), envoyée dans
  l'en-tête `Stripe-Version` de **chaque** appel. La changer, c'est relire ce document.
- **Comptes des artisans : API v2** (Accounts v2). `POST /v2/core/accounts` en JSON : France,
  tableau de bord Express, frais et pertes à la charge de la plateforme (`application`),
  configuration `recipient` avec la capacité `stripe_balance.stripe_transfers`. Stripe refuse
  désormais l'ancien `POST /v1/accounts` aux nouvelles intégrations Connect.
- **Lien d'inscription** : `POST /v2/core/account_links` (`account_onboarding`).
- **État du compte** : `GET /v2/core/accounts/{id}?include[0]=configuration.recipient`.
  Seul le statut `active` de `stripe_transfers` rend le compte actif ; `restricted`,
  `rejected`, `unsupported` le rendent « à compléter » ; tout le reste, absent compris, le
  laisse en attente. Un webhook `account.updated` ne fait que dire quel compte relire.
- **Paiements, remboursements, transferts** : API v1 (Checkout, `/v1/refunds`,
  `/v1/transfers`), inchangée.
- **Clé d'idempotence du compte** : `compte-versement-v2-<profil>`. L'API v2 rejoue une création
  réussie mais refait une création refusée : un refus ne bloque pas l'essai suivant, et un double
  clic rend le même compte.

## États

**Paiement du client**

| État | Sens | Ensuite |
| --- | --- | --- |
| `EN_ATTENTE` | page de paiement ouverte | `PAYE` |
| `PAYE` | argent reçu, gardé par la plateforme | `LIBERE` ou `REMBOURSE` |
| `LIBERE` | dû à l'artisan | `REMBOURSE` si aucun versement n'est fait |
| `REMBOURSE` | client remboursé | |

Le **litige** est un drapeau posé par-dessus l'état.

**Jamais deux paiements.** Avant d'ouvrir une page de paiement, Coup de Pro relit la
précédente chez Stripe :

| Session précédente | Ce que fait Coup de Pro |
| --- | --- |
| payée (webhook en retard) | applique le paiement, n'ouvre rien |
| encore ouverte | rend la même page |
| terminée, paiement différé pas encore réglé | refuse : « Paiement en cours de confirmation. Ne payez pas une seconde fois. » |
| expirée | ouvre une nouvelle page |

Deux clics simultanés ouvrent deux sessions, mais une seule est enregistrée : l'autre est
expirée chez Stripe avant que son adresse soit donnée. Au retour (`?paiement=retour`), le
serveur relit la session chez Stripe et confirme sans attendre le webhook ; le navigateur ne
fait que demander. Webhook et retour peuvent arriver dans n'importe quel ordre : le même
paiement Stripe ne compte qu'une fois.

**Argent reçu en trop**

Un second paiement réussi de la même mission, ou un paiement d'un autre montant ou d'une
autre devise que le prix, ne paie pas la mission. Il est relevé (journal :
« Paiement reçu en trop »), puis remboursé aussitôt (« Paiement en trop remboursé »).

| État | Sens | Suite |
| --- | --- | --- |
| `A_REMBOURSER` | remboursement pas encore fait ou refusé | Paiements → « Argent reçu en trop » → « Relancer le remboursement » |
| `REMBOURSE` | rendu au client | définitif |

Chaque essai a sa propre clé (`remboursement-en-trop-<n°>-<essai>`) : un refus gardé par
Stripe ne bloque pas la relance, et Stripe refuse de rendre plus que le paiement.

**Compte de versement de l'artisan**

| État | Sens | Ce que voit l'artisan |
| --- | --- | --- |
| aucun | jamais demandé | bouton « Recevoir mes paiements » |
| `EN_ATTENTE` | inscription Stripe pas finie | invitation à la terminer |
| `ACTIF` | peut recevoir de l'argent | compte actif |
| `RESTREINT` | Stripe vérifie ou attend une information | « À compléter » |

**Versement à l'artisan**

| État | Sens | Suite |
| --- | --- | --- |
| `EN_ATTENTE_COMPTE` | fonds libérés, compte pas actif | part tout seul dans les 15 minutes après l'activation |
| `EN_COURS` | envoi à Stripe | quelques secondes ; repris après 10 minutes si l'instance s'est arrêtée |
| `A_RELANCER` | Stripe a refusé ou n'a pas répondu | nouvelle tentative toutes les 15 minutes, 20 fois au plus |
| `EFFECTUE` | transfert fait | l'administrateur peut l'annuler |
| `ANNULE` | annulé, ou client remboursé avant | définitif |

## Cas d'erreur

| Cas | Ce que fait Coup de Pro | Ce que fait l'administrateur |
| --- | --- | --- |
| L'artisan n'a pas de compte actif | l'argent attend ; client et artisan le lisent sur la mission | rien, ou relancer l'artisan |
| Stripe en panne pendant le transfert | `A_RELANCER`, nouvelles tentatives sans risque de doublon | après 20 échecs : lire « Dernière erreur », corriger, « Relancer » |
| Mission annulée, argent reçu | remboursement intégral | si Stripe a refusé : « Rembourser le client » dans Paiements |
| Rembourser un versement déjà fait | refusé (400) | onglet Versements → « Annuler le versement », puis onglet Paiements → « Rembourser le client » |
| L'annulation du versement est refusée par Stripe | rien ne change | l'artisan n'a plus le solde nécessaire : s'entendre avec l'artisan, puis agir dans Stripe |
| Litige avant la confirmation | le client ne peut plus confirmer | « Verser à l'artisan » ou « Rembourser le client » |
| Litige après la libération, avant le versement | le versement automatique est retenu | « Relancer » le versement ou rembourser |
| Litige après le versement | rien d'automatique | répondre dans Stripe ; annuler le versement si besoin |
| Remboursement total fait dans Stripe | paiement `REMBOURSE`, versement en attente abandonné | si l'artisan était déjà payé : annuler le versement |
| Remboursement ou annulation **partiels** faits dans Stripe | ignorés | à éviter : Coup de Pro ne connaît que des montants entiers |
| Le client paie deux fois (webhook en retard, deux onglets) | second paiement remboursé tout seul | si le remboursement échoue : « Relancer le remboursement » |
| Montant ou devise payés différents du prix | mission non payée, argent remboursé | vérifier le prix de la mission |
| Stripe ne répond pas au retour du client | le paiement reste en attente ; le webhook le confirmera | rien |

- **Ne pas rembourser un litige** sans regarder Stripe : la banque a pu déjà reprendre
  l'argent au profit du client.
- Le drapeau de litige reste affiché même si le litige est gagné. L'issue se lit dans
  Stripe.
- Chaque action d'argent est dans le journal d'audit : montants et états, sans identifiant
  Stripe ni donnée personnelle.

**Diagnostic.** Quand Stripe refuse un appel, le journal de l'application écrit le chemin, le
statut, `type`, `code`, `param` et l'en-tête `Request-Id` de l'erreur : de quoi la retrouver
dans le tableau de bord Stripe (Développeurs → Journaux). Jamais la clé, ni le message de
Stripe, qui peut citer une adresse e-mail. Un webhook à la signature invalide écrit un
avertissement.

## Commission

`BAHI27_COMMISSION_POURCENTAGE`, 10 par défaut. Elle est calculée en centimes et
**arrondie au centime inférieur** : 10 % de 99,99 € donnent 9,99 €, et l'artisan reçoit
90,00 €. Les frais Stripe sont payés par la plateforme, sur sa part. L'artisan voit le
brut, la commission et le net. Le client ne voit pas la commission.

## Modes (`BAHI27_PAIEMENT_MODE`)

| Mode | Effet | Où |
| --- | --- | --- |
| `inactif` (défaut) | aucun paiement en ligne | partout |
| `simulation` | paiement, compte et versement acceptés tout de suite, sans Stripe | profil `dev` seulement ; refusé ailleurs au démarrage |
| `stripe` | Stripe Checkout, Connect et webhooks | production |

Le démarrage échoue en mode `stripe` s'il manque la clé ou le secret du webhook, et avec
une clé live sans `BAHI27_STRIPE_LIVE=true`.

## Étapes manuelles, dans l'ordre

Les noms des menus et des droits sont ceux de Stripe, qui les change parfois.

### 1. Stripe en mode test

1. Créer le compte Stripe de la plateforme, au nom de la société qui exploite le site.
   Rester en **mode test**.
2. **Activer Connect** et remplir le profil de la plateforme (nom, logo, couleurs vus par les
   artisans). Les comptes sont créés avec l'API v2 (Accounts v2) et le tableau de bord
   Express.
3. Créer une **clé restreinte** avec seulement les droits de ces appels :
   - créer, lire et expirer des sessions Checkout ; créer des remboursements ;
   - lire les PaymentIntents ;
   - créer et lire les comptes (Accounts v2), créer leurs liens d'inscription (Account Links
     v2) ;
   - créer et annuler des transferts.

   Si une clé restreinte ne propose pas les droits des comptes v2, le noter et utiliser la
   clé secrète de test pour la recette : à trancher avant le live.

   Un droit manquant se voit à la recette : le site répond « Le service de paiement ne
   répond pas », ou le versement reste « À relancer ».
4. Déclarer **deux** webhooks, vers la même adresse
   `https://<domaine>/api/paiements/webhook` :

   | Portée | Événements | Variable du secret |
   | --- | --- | --- |
   | Votre compte | `checkout.session.completed`, `checkout.session.async_payment_succeeded`, `charge.refunded`, `charge.dispute.created`, `charge.dispute.updated`, `charge.dispute.closed`, `transfer.created`, `transfer.reversed` | `BAHI27_STRIPE_SECRET_WEBHOOK` |
   | Comptes connectés | `account.updated` | `BAHI27_STRIPE_SECRET_WEBHOOK_CONNECT` |

5. Poser la clé, les deux secrets et `BAHI27_PAIEMENT_MODE=stripe`, puis redémarrer.
6. Le reverse proxy doit transmettre le corps du webhook **sans le modifier**. Sinon la
   signature ne correspond plus.

### 2. Recette en mode test

Avec les cartes et données de test de la documentation Stripe.

1. **Compte de l'artisan.** Cliquer « Recevoir mes paiements ». Si Coup de Pro répond que le
   service de paiement ne répond pas, lire la ligne « Stripe refuse » du journal de
   l'application (`type`, `code`, `param`, `request-id`), puis la requête dans Stripe. Points
   non vérifiés hors du vrai Stripe : un jeton de compte (`account_token`) exigé pour la
   France, un champ attendu par le lien d'inscription. Corriger le code avant d'aller plus loin.
   Cliquer une seconde fois juste après : un seul compte dans Stripe.
2. Finir l'inscription : l'état passe à « Actif » au retour sur le site. Vérifier aussi que
   Stripe envoie bien `account.updated` pour ce compte v2 (Webhooks → événements) ; sinon,
   l'état ne change qu'au retour de l'artisan sur « Mes versements ».
3. Parcours complet : paiement, mission, confirmation. Le versement est « Versé », et le
   montant dans Stripe est le net.
4. Même parcours avec un artisan **sans** compte : le client et l'artisan lisent que
   l'argent attend. Activer le compte : le versement part dans les 15 minutes.
5. Annuler une mission payée : remboursement dans Stripe, « Remboursé » sur le site.
6. Annuler un versement fait, puis rembourser le client.
7. Ouvrir un litige avec la carte de test prévue : « Contesté le » apparaît dans Paiements.
8. Renvoyer un événement depuis Stripe : aucun effet en double.
9. **Double paiement.** Ouvrir la page de paiement, revenir en arrière, recliquer « Payer » :
   même page Stripe. Désactiver le webhook, payer : au retour, la mission est payée quand même.
   Réactiver le webhook et renvoyer l'événement : rien de plus.
10. **Paiement en trop.** Payer dans deux onglets ouverts avant le premier paiement (si Stripe
    le permet encore) : le second est remboursé, visible dans « Argent reçu en trop ».

### 3. Aspects légaux et de conformité (à faire valider)

- **CGU et conditions de vente :** le séquestre, la confirmation de fin, le délai au-delà
  duquel l'administrateur libère sans confirmation, les remboursements, les litiges, le
  droit de rétractation (prestations à domicile).
- **Rôle de la plateforme :** intermédiaire ou vendeur. Mentions obligatoires d'une place
  de marché.
- **Garde de fonds pour des tiers :** elle peut relever de la réglementation des services
  de paiement. Faire confirmer que Connect couvre le montage, et la durée maximale de
  garde.
- **Commission :** affichage avant la mission, facturation à l'artisan, TVA. Coup de Pro
  n'émet **aucune facture**.
- **Déclaration annuelle des revenus des vendeurs** par les plateformes (DAC7).
- **Données personnelles :** Stripe est cité dans la politique de confidentialité, avec
  l'adresse e-mail de l'artisan qui lui est transmise. Faire valider la formulation.

### 4. Passage en mode live

1. Activer le compte Stripe live (société, compte bancaire, activité) et Connect en live.
2. Partir d'une base qui n'a pas servi à la recette : les comptes `acct_…` de test
   n'existent pas en live.
3. Recréer en live la clé restreinte et les **deux** webhooks. Remplacer les trois
   secrets, puis poser `BAHI27_STRIPE_LIVE=true`.
4. Faire un vrai petit paiement de bout en bout, jusqu'au versement, puis l'annuler et le
   rembourser (`docs/mise-en-production.md`, étape 12).
5. Surveiller les versements et remboursements à relancer (`docs/mise-en-production.md`, « Surveillance »).
