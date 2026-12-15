# Décisions d'architecture

Une décision par fichier : le contexte, le choix, ses conséquences. Les décisions plus
anciennes ou plus petites sont dans le journal de `PLAN.md`.

| N° | Décision | Phase |
| --- | --- | --- |
| [001](001-stripe-par-http.md) | Appeler Stripe par HTTP, sans bibliothèque | 11, confirmée en 13 |
| [002](002-comptes-express-et-transferts-separes.md) | Comptes Express, paiements et transferts séparés | 13 |
| [003](003-commission-en-pourcentage-entier.md) | Commission en pourcentage entier, arrondie au profit de l'artisan | 13 |
| [004](004-un-seul-transfert-par-mission.md) | Un seul transfert par mission, même après une panne | 13 |
| [005](005-remboursement-et-litige.md) | Remboursements et litiges autour du versement | 13 |
| [006](006-webhooks-a-deux-secrets.md) | Une URL de webhook, deux secrets | 13 |
