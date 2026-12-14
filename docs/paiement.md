# Paiement : ce que l'humain doit faire

Ce document dit ce que le code fait déjà, puis les étapes manuelles dans l'ordre. Rien
ici n'est un avis juridique : tout ce qui touche au droit, à la fiscalité et à la
conformité est **à faire valider par un juriste ou un expert-comptable**.

## Ce que le code fait

- **Séquestre simple.**
  - Le client paie la mission depuis son détail, après l'acceptation de l'offre.
  - L'artisan ne peut pas commencer l'intervention tant que le paiement n'est pas reçu
    (400).
  - Après la fin de l'intervention, le client confirme : le paiement passe à « versé »
    (`LIBERE`), c'est-à-dire **dû à l'artisan**.
  - Une mission annulée est remboursée intégralement si le paiement était reçu.
- **Stripe Checkout hébergé.** Le client saisit sa carte chez Stripe. Le site ne voit ni
  ne stocke aucune donnée de carte : seulement l'identifiant de la session Checkout et
  celui du paiement (`pi_…`).
- **Webhook signé** sur `POST /api/paiements/webhook`.
  - La signature HMAC-SHA256 de l'en-tête `Stripe-Signature` est vérifiée, avec une
    tolérance de 5 minutes. Sinon, la réponse est 400.
  - Un événement déjà reçu est ignoré (idempotence par son identifiant).
  - Événements utilisés :
    - `checkout.session.completed` et `checkout.session.async_payment_succeeded` :
      paiement reçu ;
    - `charge.refunded` : remboursement constaté ;
    - `charge.dispute.created` : litige.
  - Les autres événements sont acceptés et ignorés.
- **Litige.** Un litige bloque la confirmation par le client. L'administrateur tranche
  dans « Paiements » : il verse le paiement ou il rembourse. Chaque décision est
  journalisée.
- **Appels sortants** : chaque création de session et chaque remboursement portent une
  clé d'idempotence, ce qui évite le double remboursement en cas de nouvel essai.
- **Ce que le code ne fait pas :**
  - **aucun virement automatique vers l'artisan.** L'argent reste sur le compte Stripe
    de la plateforme ; « versé » veut dire « dû » ;
  - aucune commission ;
  - aucune facture.

## Modes (`BAHI27_PAIEMENT_MODE`)

| Mode | Effet | Où |
| --- | --- | --- |
| `inactif` (défaut) | aucun paiement en ligne : les missions se déroulent comme avant | partout |
| `simulation` | le paiement est accepté tout de suite, sans Stripe | profil `dev` seulement ; refusé ailleurs au démarrage |
| `stripe` | Stripe Checkout et webhooks | production |

En mode `stripe`, le démarrage échoue si `BAHI27_STRIPE_CLE_SECRETE` ou
`BAHI27_STRIPE_SECRET_WEBHOOK` manque. Une clé live (`sk_live_…`, `rk_live_…`) est
refusée tant que `BAHI27_STRIPE_LIVE=true` n'est pas posé. Une clé de test ne peut donc
pas être remplacée par une clé live par erreur.

| Variable | Rôle |
| --- | --- |
| `BAHI27_PAIEMENT_MODE` | `inactif`, `stripe` ou `simulation` |
| `BAHI27_STRIPE_CLE_SECRETE` | clé secrète (de préférence une clé restreinte `rk_…`), secret |
| `BAHI27_STRIPE_SECRET_WEBHOOK` | secret de signature du point de terminaison (`whsec_…`), secret |
| `BAHI27_STRIPE_LIVE` | `true` seulement pour accepter une clé live |
| `BAHI27_STRIPE_API` | adresse de l'API, `https://api.stripe.com` par défaut (à ne changer que pour des tests) |

Les secrets vont dans le coffre de l'hébergeur, jamais dans le dépôt ni dans les
journaux.

## Étapes manuelles, dans l'ordre

### 1. Compte Stripe en mode test

1. Créer le compte Stripe de la plateforme, au nom de la société qui exploite le site.
2. Rester en **mode test**.
3. Créer une **clé restreinte** qui permet seulement de créer des sessions Checkout et
   des remboursements. Les noms exacts des droits sont à vérifier dans le tableau de
   bord. Pendant la recette, un droit manquant se voit tout de suite : le site répond
   « Le service de paiement ne répond pas ».
4. Dans « Développeurs → Webhooks », ajouter le point de terminaison
   `https://<domaine>/api/paiements/webhook`, avec les événements :
   - `checkout.session.completed` ;
   - `checkout.session.async_payment_succeeded` ;
   - `charge.refunded` ;
   - `charge.dispute.created`.
5. Copier le secret de signature (`whsec_…`) dans `BAHI27_STRIPE_SECRET_WEBHOOK` et la
   clé dans `BAHI27_STRIPE_CLE_SECRETE`. Poser `BAHI27_PAIEMENT_MODE=stripe`.
6. Vérifier que le reverse proxy transmet le corps du webhook **sans le modifier**
   (pas de recompression ni de réécriture). Sinon la signature ne correspond plus.

### 2. Recette en mode test

1. Parcours complet avec la carte de test `4242 4242 4242 4242` : acceptation,
   paiement, démarrage, fin, confirmation par le client.
2. Annuler une mission payée : le remboursement doit apparaître dans Stripe, puis
   « Remboursé » sur le site.
3. Ouvrir un litige avec la carte de test prévue par Stripe pour les litiges : le
   paiement doit apparaître « En litige » dans « Paiements » côté administration.
4. Rejouer un événement depuis le tableau de bord Stripe : aucun effet en double.

### 3. Versement aux artisans (à décider)

Le code s'arrête à « dû à l'artisan ». Pour verser réellement, il faut choisir une
solution et la faire développer :

- **Stripe Connect.**
  - Chaque artisan ouvre un compte connecté, avec la vérification d'identité de Stripe.
  - La plateforme lui transfère le montant au moment de « versé ».
  - C'est la voie la plus simple à automatiser : elle demande un développement et une
    nouvelle étape d'inscription pour l'artisan.
- **Virement manuel** par la comptabilité, à partir de la liste « Versé » du tableau de
  bord. Cela suffit pour un démarrage à petit volume.

Garder des fonds pour le compte de tiers peut relever de la réglementation des services
de paiement. Stripe Connect est conçu pour couvrir ce cas ; un virement manuel depuis le
compte de la plateforme peut ne pas l'être. **À faire valider par un juriste.**

### 4. Aspects légaux et de conformité (à faire valider)

- **CGU et conditions de vente :** le séquestre, le moment du paiement, la confirmation
  de fin, le délai au-delà duquel l'administrateur verse sans confirmation, les
  remboursements, les litiges, le droit de rétractation (prestations à domicile).
- **Rôle de la plateforme :** intermédiaire ou vendeur. Mentions obligatoires d'une
  place de marché (information sur les professionnels, classement, avis).
- **Fiscalité :**
  - TVA sur les prestations et sur une éventuelle commission ;
  - factures (qui les émet, pour qui) ;
  - déclaration annuelle des revenus des vendeurs par les plateformes (DAC7).
- **Commission :** montant, affichage au client et à l'artisan, facturation.
  Aujourd'hui, aucune commission n'est prise.
- **Données personnelles :** Stripe est un sous-traitant (ou un responsable distinct)
  à citer dans la politique de confidentialité, avec les transferts hors UE.
- **Lutte contre la fraude :** activer Radar et 3-D Secure, que Checkout gère par
  défaut. Décider de la conduite à tenir face aux litiges.

### 5. Passage en mode live

1. Activer le compte Stripe live : identité de la société, compte bancaire, activité
   déclarée.
2. Recréer en live la clé restreinte et le point de terminaison webhook, avec les mêmes
   événements.
3. Poser les nouvelles valeurs de `BAHI27_STRIPE_CLE_SECRETE` et
   `BAHI27_STRIPE_SECRET_WEBHOOK`, puis `BAHI27_STRIPE_LIVE=true`.
4. Faire un premier paiement réel de faible montant, puis le rembourser.
5. Surveiller les erreurs `Remboursement du paiement … a relancer` dans les journaux :
   elles demandent une action de l'administrateur.
