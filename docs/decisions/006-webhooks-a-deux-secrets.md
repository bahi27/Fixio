# 006. Une adresse de webhook, deux secrets

**Contexte.** Stripe signe avec deux secrets différents les événements de la plateforme et ceux des
comptes connectés (`account.updated`).

**Choix.** Une seule route publique, `POST /api/paiements/webhook`, qui essaie les deux secrets (400
si aucun ne correspond). Chaque événement n'est traité qu'une fois, grâce à son identifiant.

**Écarté.** Une seconde route publique : une surface de plus à protéger, sans gain.

**Conséquences.** Le second secret est facultatif au démarrage. Sans lui, l'état d'un compte n'est
relu que lorsque l'artisan revient sur « Mes versements » : il faut le poser en production.
