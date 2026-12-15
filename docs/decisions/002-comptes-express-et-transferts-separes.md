# 002. Comptes Express, paiements et transferts séparés

**Contexte.** L'argent doit rester chez la plateforme jusqu'à la fin confirmée de la
mission, puis aller à l'artisan. Le choix du modèle vient du propriétaire.

**Décision.**
- Chaque artisan vérifié ouvre un compte **Express** : Stripe recueille son identité et
  son compte bancaire sur ses propres pages.
- Le client paie la plateforme, puis la plateforme crée un transfert vers l'artisan. Le
  transfert cite la charge du client (`source_transaction`) : il n'attend pas que le solde
  de la plateforme soit disponible.
- Le compte est créé avec `country=FR` et la seule capacité `transfers`.
- Nous gardons l'identifiant du compte et son état (`EN_ATTENTE`, `ACTIF`, `RESTREINT`),
  rien d'autre.

**Conséquences.**
- La plateforme supporte les frais Stripe, les remboursements et les litiges.
- Un artisan établi hors de France n'est pas géré.
- **À vérifier en mode test** : Stripe refuse la capacité `transfers` seule dans certains
  pays. La documentation lue ne tranche pas pour la France. En cas de refus, il faut
  ajouter `capabilities[card_payments][requested]=true` dans
  `PaiementStripe.creerCompteVersement`. L'inscription de l'artisan peut alors demander
  plus d'informations.
- Les adresses de retour de l'inscription viennent de la première origine de
  `BAHI27_ORIGINES_AUTORISEES`, comme les liens des e-mails. Pas de variable de plus, et
  aucun risque qu'elles pointent vers un autre site.
