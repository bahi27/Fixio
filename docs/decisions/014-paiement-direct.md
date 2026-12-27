# 014. Paiement direct entre client et artisan

**Contexte.** Le site ne veut plus manier d'argent ni prendre de commission. Le code Stripe
(décisions 001 à 006) fonctionne et doit rester.

**Choix.** `BAHI27_PAIEMENT_MODE=inactif`, en production comme en développement. L'artisan coche les
moyens qu'il accepte (virement, carte sur place, espèces, chèque) ; il en faut un pour proposer une
offre. Le client les voit sur l'offre puis sur la mission. Mission terminée : « J'ai payé » (client)
et « Paiement reçu » (artisan), deux dates sur la mission, sans effet sur son statut ni sur l'avis.

**Écarté.** Supprimer le code Stripe ; demander un IBAN ou un lien de paiement ; figer les moyens sur
chaque offre (on lit le profil : plus simple, et l'artisan peut corriger).

**Conséquences.** Les menus « Paiements » sont retirés, leurs pages restent (`PAIEMENT_EN_LIGNE` dans
`sections.ts`). Remettre `stripe` réactive tout côté serveur, mais il faut remettre ces menus.
