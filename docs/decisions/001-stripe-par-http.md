# 001. Appeler Stripe par HTTP, sans bibliothèque

**Contexte.** L'application fait huit appels à Stripe et lit ses webhooks.

**Choix.** Le client HTTP de Java, dans `app/…/paiement/`, derrière le port `Paiement` du domaine.

**Écarté.** La bibliothèque officielle : une dépendance de plus à suivre, pour huit appels.

**Conséquences.**
- La signature des webhooks et la lecture des événements sont à notre charge, donc testées ici.
- La version de l'API est celle du compte Stripe. Avant de la changer, refaire la recette de
  `docs/paiement.md`.
