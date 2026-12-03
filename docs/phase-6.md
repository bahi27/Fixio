# Phase 6 : authentification web sécurisée et interface

Branche : `phase-6` (créée depuis `phase-5a` terminée). Préfixe de commit : `(web)` pour le front, `(securite)` pour le back.
Autonome : pas d'arrêt pour question. Décisions prises ci-dessous.

## Décisions (ne pas redemander)
- Front : React 18 + TypeScript strict + Vite, dossier `front/`. Tests E2E : Playwright. Tests unitaires : Vitest + Testing Library.
- Paquets npm autorisés : react, react-dom, react-router-dom, @tanstack/react-query, zod, vite, typescript, vitest, @testing-library/react, @playwright/test, eslint + plugins officiels, prettier. Tout autre paquet : le noter dans le rapport avec la raison et sa licence (MIT/Apache/BSD uniquement). Versions figées par `package-lock.json`.
- Pas de bibliothèque de composants lourde. CSS simple avec variables (design tokens), pas de police externe (polices système).
- Jeton : AUCUN jeton stocké dans le navigateur côté JavaScript (pas de localStorage, pas de sessionStorage).

## Chantier A : authentification par cookie (back)
1. Au login, le serveur pose un cookie : `HttpOnly`, `Secure` en prod, `SameSite=Strict`, préfixe `__Host-` en prod, `Path=/`, durée absolue 24 h. La valeur est le jeton opaque déjà en place (hash SHA-256 en base).
2. Le jeton `Authorization: Bearer` reste accepté pour Swagger/outils, le cookie pour le web.
3. Protection CSRF : jeton CSRF par session (double submit signé ou synchronizer token), exigé sur POST/PUT/PATCH/DELETE. Endpoint `GET /api/csrf`. Vérification en plus de l'en-tête `Origin` qui doit appartenir à la liste blanche.
4. Logout : révoque le jeton en base ET efface le cookie. Changement de mot de passe et désactivation : révoquent toutes les sessions.
5. Tests : cookie avec les bons attributs, requête sans CSRF refusée (403), mauvaise origine refusée, logout invalide le cookie, pas de jeton dans le corps de la réponse web.

## Chantier B : socle du front
1. `front/` : Vite + React + TS strict (`strict`, `noUncheckedIndexedAccess`), ESLint, Prettier, Vitest.
2. Appels API : un seul module `api/` qui envoie `credentials: 'same-origin'`, ajoute l'en-tête CSRF, gère 401 (retour à la connexion), 429 (message clair), 409 (message clair).
3. Les types de réponse sont validés avec zod ; les types TypeScript sont dérivés des schémas.
4. Dev : proxy Vite vers l'API, pour rester en même origine.
5. Structure : `src/api`, `src/pages`, `src/composants`, `src/styles` (tokens), `src/auth`. Une page = un fichier, composants petits.
6. Textes en français, centralisés dans un seul fichier pour faciliter une traduction plus tard.

## Chantier C : design (reprendre la maquette fournie)
Tokens : bleu principal #1B3F8B, texte #1A1F2B, texte secondaire #4A5468, fond #F4F6FA, bordures #D5DAE3, succès #0F6B3A (fond #E8F3EC), erreur #B3261E, focus #F5B800. Police système, corps 18 px, boutons min 48 px de haut, rayon 6 px, bordure haute bleue de 4 px sous l'en-tête. Pas de marque ni logo d'un État : l'inspiration est la sobriété, la lisibilité et l'accessibilité.
Règles : contraste 4,5:1 minimum, focus visible, vrais `<button>`/`<a>`/`<label>`, un seul `<h1>` par page, messages d'erreur près du champ ET résumé en haut, navigation clavier complète.

## Chantier D : écrans
Public : accueil (explication en 3 étapes, garanties), inscription, connexion.
Client : liste « Mes demandes », nouvelle demande (titre, métier, description, budget, date, adresse, photos), détail avec offres reçues et bouton « Accepter » avec confirmation, « Mes missions », détail de mission avec avancement et annulation.
Artisan : demandes disponibles de son métier (ville et code postal seulement), formulaire d'offre (prix, date, durée, message), mes offres, mes missions avec changement d'état.
Admin : vérification des artisans (liste, approuver/refuser).
Chaque écran : états chargement, vide, erreur, succès.

## Chantier E : tests et CI
1. Playwright : parcours complets sur un back réel de test (profil dev + base Testcontainers ou Postgres de CI) : inscription client, inscription artisan, publication de demande, offre, acceptation, mission visible des deux côtés ; tentative d'accès à la ressource d'un autre utilisateur refusée ; logout puis retour refusé.
2. Contrôles d'accessibilité automatiques (@axe-core/playwright) sur chaque écran principal, zéro violation critique.
3. CI GitHub Actions : job front (npm ci, lint, typecheck, vitest, build) et job E2E. Dependabot pour npm et Maven.
4. Build de production : `front/dist` servi par le back (même origine) OU par le reverse proxy ; documenter le choix dans `docs/mise-en-production.md`.

## Fin de phase
Lancer réellement le tout en local, dérouler un parcours à la main, mettre à jour PLAN.md et docs. Ne pas toucher à main.

## Rapport final
Ce qui est fait, ce qui manque, paquets npm ajoutés avec licence, écarts, commandes pour vérifier, ce que l'humain doit faire à la main (hébergement, domaine, TLS, proxy, sauvegardes).
