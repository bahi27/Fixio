# 008. Nom du produit séparé du nom de code

**Contexte.** Le nom du produit peut changer ; les paquets, variables et volumes ne doivent pas suivre.

**Choix.** « Coup de Pro » est écrit à deux endroits : `front/src/config/marque.ts` et `bahi27.application.nom`
(`application.yml`). Tout ce qui est technique porte le nom de code `bahi27`.

**Écarté.** Le nom du produit dans le code et les variables : chaque changement de nom casserait les
installations.

**Conséquences.** Changer de nom, c'est ces deux réglages (le titre des pages suit) puis la
documentation. Un test du site échoue si l'ancien nom revient.
