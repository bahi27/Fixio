# 011. Un seul gabarit pour les pages de détail (remplacée par la 013)

**Contexte.** Les pages de mission, de demande ou de paiement empilaient tout, sans ordre : on ne savait
ni où l'on était ni quoi faire.

**Choix.** `PageDetail` et `CorpsDetail` (`front/src/composants/PageDetail.tsx`) : titre précis, statut,
trois repères, « Prochaine étape » avec la seule action principale, puis cinq sections au plus. Les
règles qui choisissent la phrase et l'action sont des fonctions pures (`suiteMission.ts`,
`suiteDemande.ts`). La section ouverte est dans l'adresse (`#messages`).

**Écarté.** Une bibliothèque d'onglets ; le rôle ARIA `tab`, car les sections ont chacune leur lien.

**Conséquences.** Une liste ouvre une page ; on agit sur la page. Sans rien à faire, l'action principale
est le lien le plus utile. Un statut nouveau demande sa phrase dans `textes.suite`.
