# 002. Comptes Express, paiements et transferts séparés

**Contexte.** L'argent reste chez la plateforme jusqu'à la fin confirmée, puis va à l'artisan.

**Choix.** Un compte Stripe Express par artisan vérifié (`country=FR`, capacité `transfers`). Le
client paie la plateforme, qui crée ensuite un transfert lié à ce paiement (`source_transaction`).

**Écarté.** Le paiement direct à l'artisan : l'argent partirait avant la fin de la mission.

**Conséquences.**
- La plateforme supporte les frais, les remboursements et les litiges. France seulement.
- Aucune identité ni IBAN ici : seulement le numéro du compte et son état.
- **À vérifier en mode test** : si Stripe refuse `transfers` seule, ajouter `card_payments` dans
  `PaiementStripe.creerCompteVersement`.
