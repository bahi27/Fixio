# 005. Remboursements et litiges autour du versement

**Contexte.** Chez Stripe, rembourser un client n'annule pas le transfert fait à l'artisan : sans
règle, la plateforme paierait deux fois.

**Choix.** Avant le transfert, un remboursement l'abandonne dans la même transaction. Pendant ou
après, il est refusé : l'administrateur annule d'abord le versement. Un litige bloque la confirmation
et le versement automatique ; l'administrateur décide. Tous les cas : `docs/paiement.md`.

**Écarté.** Les montants partiels et l'annulation automatique : trop de cas, peu de besoin.

**Conséquences.**
- Un litige reste affiché même gagné ; son issue se lit dans Stripe.
- Si l'artisan n'a plus le solde, Stripe refuse l'annulation : le cas se règle à la main.
