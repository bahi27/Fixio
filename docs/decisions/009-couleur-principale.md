# 009. Couleur principale : un bleu vif

> Remplacée par la décision [010](010-identite-coup-de-pro.md).

**Contexte.** La couleur devait être celle que le marché utilise le plus. Relevé du 2026-12-15 :
MesDépanneurs, Yoojo et Houzz sont en bleu vif ; TaskRabbit est en vert.

**Choix.** `#1D4ED8`, défini dans `front/src/styles/tokens.css` seulement. Le blanc posé dessus garde
un contraste supérieur à 4,5:1, vérifié par axe.

**Écarté.** Le vert : il est réservé aux réussites, comme le rouge aux erreurs et aux suppressions.

**Conséquences.** Une seule couleur d'accent. Changer de couleur, c'est changer les trois variables
`--accent`, `--accent-fonce` et `--accent-pale`, puis relancer les tests d'accessibilité.
