# 006. Une URL de webhook, deux secrets

**Contexte.** Stripe distingue les événements de la plateforme (paiements, transferts,
litiges) de ceux des comptes connectés (`account.updated`). Ce sont deux points de
terminaison, chacun avec son secret de signature.

**Décision.**
- Les deux pointent vers la même route publique, `POST /api/paiements/webhook`. Aucune
  route publique nouvelle.
- L'application essaie `BAHI27_STRIPE_SECRET_WEBHOOK`, puis
  `BAHI27_STRIPE_SECRET_WEBHOOK_CONNECT`. Aucun ne correspond : 400.
- Chaque événement n'est traité qu'une fois, grâce à son identifiant gardé en base.

**Conséquences.**
- Le second secret est facultatif, pour ne pas casser un déploiement existant. Sans lui,
  l'état du compte n'est relu que lorsque l'artisan revient sur « Mes versements ». Un
  compte bloqué plus tard par Stripe ne serait alors pas vu. Il faut donc le poser en
  production.
