# Phase 9 : refonte visuelle

Objectif : un site au style des petites annonces (fond blanc et gris très clair, accent
`#1B3F8B`, boutons arrondis, beaucoup d'espace), **sans toucher à la logique** : ni appel
d'API, ni règle, ni texte de sécurité ne change. Seuls la présentation (CSS, balisage,
icônes) et les textes d'aide changent.

## Point de départ

La phase 6 a déjà posé une grande partie du style :
- jetons de couleur avec l'accent `#1b3f8b` ;
- en-tête fixe avec menu replié sur mobile ;
- cartes d'annonce, pastilles de statut, offres avec le prix en grand et un seul bouton ;
- icônes SVG inline.

La phase 9 part donc d'un audit écran par écran contre la consigne, corrige les écarts
trouvés, puis garde des captures avant et après.

## Tâches

1. **Captures reproductibles.**
   - Un script Playwright hors CI (`front/captures/`) crée un jeu de données réaliste
     par l'interface, puis photographie les écrans principaux en bureau et en mobile dans
     `docs/captures/<avant|apres>/`.
   - Captures « avant » prises sur l'état de la phase 8.
2. **Audit et corrections.** Les points de la consigne, écran par écran :
   - en-tête : logo, recherche, compte, « Déposer une demande », menu replié sur mobile ;
   - accueil : titre court, recherche, catégories avec icônes, grille de cartes, aucun
     paragraphe explicatif ;
   - listes en cartes : photo ou icône du métier, titre sur 2 lignes au plus, prix, ville,
     pastille de statut ;
   - offres : prix en grand, artisan et badge vérifié, un bouton « Accepter » ;
   - formulaires : une colonne, aide courte.
3. **Fin de phase.**
   - Captures « après ».
   - Vitest, lint, typecheck, Playwright et axe verts ; build complet ; PLAN.md ; rapport.

## Décisions (option la plus simple et la plus sûre)

- **Accueil d'un visiteur sans grille des dernières demandes.** L'afficher exigerait une
  nouvelle route publique, interdite sans accord, et exposerait les demandes des clients à
  tout le monde. La grille s'affiche pour un client (ses demandes) et pour un artisan
  (demandes disponibles). Le visiteur voit la recherche, les catégories et trois garanties
  d'une ligne.
- **Écrans d'administration inchangés dans leur structure.** Ce sont des outils de travail,
  hors du public visé par le style « annonces ». Ils héritent des jetons.
- **Script de captures hors CI.** Il demande un serveur et un administrateur réels, comme
  les parcours E2E, et la CI ne doit pas produire d'images.

## Critères de fin

- Chaque point de la consigne est vérifié sur les captures « après » et noté dans le
  rapport.
- Aucun fichier de `front/src/api/`, aucune règle (`regles.ts`) ni aucun test de logique ne
  change. Les tests Vitest existants passent sans modification de leurs attentes, sauf un
  libellé purement visuel, alors noté.
- Lint, typecheck, Vitest, Playwright avec axe : verts. Build complet vert.
- `docs/captures/avant/` et `docs/captures/apres/`, PLAN.md, rapport
  `docs/rapports/phase-9.md`.
