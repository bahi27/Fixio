# 004. Un seul transfert par mission, même après une panne

**Contexte.** L'appel à Stripe et l'écriture en base ne peuvent pas être dans une même
transaction. Une panne entre les deux ne doit ni perdre ni doubler un versement.

**Décision.**
1. Le transfert est créé en base **dans la transaction de la libération**. Une contrainte
   d'unicité garantit un seul transfert par mission et par paiement.
2. Avant l'appel, il passe à `EN_COURS` sous verrou optimiste : une seule instance
   l'envoie. Aucune transaction n'est ouverte pendant l'appel.
3. L'appel porte une clé d'idempotence qui ne change jamais (`transfert-<id>`).
4. Un échec donne `A_RELANCER`. Une tâche planifiée reprend toutes les 15 minutes, sous
   le verrou `verrou_tache`, jusqu'à 20 tentatives. Elle reprend aussi les `EN_COURS` de
   plus de 10 minutes, laissés par une instance arrêtée pendant l'appel.
5. Si Stripe a créé le transfert sans que nous l'ayons enregistré, `transfer.created` le
   rattrape par notre identifiant, présent dans ses métadonnées.

**Conséquences.**
- Quand un artisan active son compte, l'argent en attente part à la reprise suivante :
  jusqu'à 15 minutes.
- Stripe garde une clé d'idempotence 24 heures au moins. Il faudrait plus de 24 heures de
  panne, **et** un webhook `transfer.created` perdu, pour que la clé ne protège plus. Même
  alors, Stripe refuse que les transferts d'une charge dépassent son montant : un second
  transfert de 90 % serait rejeté. Cette protection disparaît si la commission atteint
  50 %.
