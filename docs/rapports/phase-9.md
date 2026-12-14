# Rapport de la phase 9 : refonte visuelle

Branche `phase-9` (depuis `phase-8`). Le travail est sur `feature/web-refonte-visuelle`,
fusionné en `--no-ff`.

## Constat

La phase 6 avait déjà appliqué l'essentiel du style demandé. L'audit des captures
« avant » (`docs/captures/phase-9/avant`) contre chaque point de la consigne donne :

| Point de la consigne | État avant | Après |
| --- | --- | --- |
| Fond blanc et gris très clair, accent `#1B3F8B`, boutons arrondis, espace | conforme | inchangé |
| En-tête fixe : logo, recherche, compte, « Déposer une demande » ; menu replié sur mobile | conforme, mais exemple de recherche coupé sur ordinateur | exemple court, lisible |
| Accueil : titre court, recherche, catégories avec icônes, grille de cartes, sans paragraphe | conforme pour client et artisan ; visiteur sans grille (voir écarts) | inchangé |
| Listes en cartes : photo ou icône du métier, titre sur 2 lignes, prix, ville, statut | conforme | inchangé |
| Offres : prix en grand, artisan et badge vérifié, un bouton « Accepter » | conforme | inchangé |
| Formulaires : une colonne, aide courte | conforme | inchangé |
| Icônes SVG inline, accessibilité | conforme (axe sans violation) | inchangé |
| (constaté) Pied de page sur une page courte | collé au contenu, bande blanche dessous | en bas de l'écran |
| (constaté) Suppression du compte | bouton bleu, comme une action ordinaire | rouge plein (6,5:1) |

## Fait

- Script de captures :
  - adresse du site configurable (`CAPTURES_SITE`), car le port 5173 est celui de
    `npm run dev` ;
  - écrans du compte et des pages légales ajoutés.
- Captures avant et après : `docs/captures/phase-9/` (23 images chacune, avec un index).
- Trois corrections de présentation, en CSS et dans un libellé :
  - `src/styles/base.css` : le pied de page reste en bas de l'écran ;
  - `src/styles/pages.css` et `src/styles/tokens.css` : la zone de suppression passe en
    rouge, avec un nouveau jeton `--erreur-fonce` ;
  - `src/composants/Recherche.tsx` et `src/textes.ts` : la recherche de l'en-tête prend
    l'exemple court `exempleCourt`.
- Aucun fichier de `src/api/`, `regles.ts` ni aucun test n'a changé.

## Vérifications

- Lint, typecheck : OK. Vitest : 100/100.
- Playwright avec axe : 40/40, en local contre le jar en profil `dev`.
- Build complet `mvn -q clean verify` : EXIT=0. Le back n'a pas changé ; le build est relancé
  avant la fusion, comme l'exige la règle.

## Écarts

- **Accueil d'un visiteur sans grille des dernières demandes.** Il faudrait une route
  publique nouvelle (interdite sans accord), qui exposerait les demandes des clients. À
  décider par le propriétaire.
- **Écrans d'administration** : structure inchangée (outils de travail).
- **Une seule branche de tâche** pour les trois tâches, qui sont courtes et touchent les
  mêmes fichiers.

## Risques

- Les captures sont prises dans Chromium sous Linux (police système sans graisse grasse,
  champs de fichier en anglais). Le rendu sur un poste réel peut différer légèrement.
