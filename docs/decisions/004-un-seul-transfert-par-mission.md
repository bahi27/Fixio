# 004. Un seul transfert par mission, même après une panne

**Contexte.** L'appel à Stripe et l'écriture en base ne tiennent pas dans une même transaction.

**Choix.** Le transfert est écrit en base avec la confirmation de fin (unicité par mission), passe à
`EN_COURS` sous verrou optimiste, puis part avec une clé d'idempotence fixe (`transfert-<id>`). Une
tâche reprend les échecs toutes les 15 minutes, 20 fois au plus ; `transfer.created` rattrape le reste.

**Écarté.** Appeler Stripe dans la transaction : une panne pourrait perdre ou doubler un versement.

**Conséquences.**
- Compte activé après coup : l'argent part dans les 15 minutes.
- La clé protège 24 heures au moins. Au-delà, Stripe refuse encore de dépasser le montant payé,
  sauf si la commission atteint 50 %.
