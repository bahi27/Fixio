# 002. Comptes Accounts v2, paiements et transferts séparés

**Contexte.** L'argent reste chez la plateforme jusqu'à la fin confirmée, puis va à l'artisan. Stripe refuse `POST /v1/accounts` aux nouvelles intégrations Connect.

**Choix.** Un compte Accounts v2 par artisan vérifié : France, tableau de bord Express, frais et pertes à la charge de la plateforme, configuration `recipient` (capacité `stripe_balance.stripe_transfers`), adresse e-mail exigée par Stripe. Inscription par `/v2/core/account_links`. Une seule version d'API (`ClientStripe.VERSION_API`) sur chaque appel. Le client paie la plateforme (Checkout v1), qui crée ensuite un transfert lié à ce paiement (`source_transaction`). Avant toute nouvelle page de paiement, la précédente est relue chez Stripe ; un paiement en trop est remboursé automatiquement.

**Écarté.** Le paiement direct à l'artisan : l'argent partirait avant la fin de la mission. Les comptes v1 : refusés par Stripe. Une bibliothèque Stripe : aucune nouvelle dépendance.

**Conséquences.**
- La plateforme supporte les frais, les remboursements et les litiges. France seulement.
- Aucune identité ni IBAN ici : seulement le numéro du compte, son état et l'e-mail envoyé à Stripe.
- **À vérifier en mode test** : jeton de compte exigé pour la France, transfert v1 vers un compte v2, `account.updated` pour un compte v2 (`docs/paiement.md`, recette).
