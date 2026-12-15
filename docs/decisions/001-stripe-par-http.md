# 001. Appeler Stripe par HTTP, sans bibliothèque

**Contexte.** La consigne de la phase 13 dit le SDK Stripe « déjà présent ». Il ne l'est
pas : depuis la phase 11, l'adaptateur appelle l'API avec le client HTTP de Java.

**Décision.** Garder l'appel HTTP. Tout ce qui est propre à Stripe est dans
`app/…/paiement/`, derrière le port `Paiement` du domaine.

**Conséquences.**
- Aucune dépendance nouvelle à suivre, huit appels en tout.
- La signature des webhooks et la lecture des événements sont à notre charge, donc
  testées chez nous, contre un serveur HTTP local.
- La version de l'API est celle du compte Stripe, car nous n'envoyons pas d'en-tête de
  version. Avant de la changer dans Stripe, refaire la recette de `docs/paiement.md`.
