# front

Le site web (React, TypeScript, Vite).

| Dossier                       | Contenu                                                                           |
| ----------------------------- | --------------------------------------------------------------------------------- |
| `src/pages`, `src/composants` | une page par fichier ; champs, boutons, listes, menus                             |
| `src/api`                     | seul endroit qui appelle le serveur ; chaque réponse est vérifiée par zod         |
| `src/auth`                    | session et accès par rôle                                                         |
| `src/textes`                  | tous les textes : `fr.ts` (accueil, sécurité), `legaux.ts`, `index.ts` (le reste) |
| `src/config/marque.ts`        | nom de l'application                                                              |
| `src/styles`                  | couleurs et tailles dans `tokens.css`, jamais ailleurs                            |

**Lancer** : `npm ci`, puis `npm run dev`, avec le serveur sur le port 8080 (sinon `BAHI27_API`).

**Tester** : `npm run lint && npm run typecheck && npm test`. Pour les parcours dans un navigateur,
`npx playwright install chromium` une fois, puis `npm run e2e`. Il faut le port 5173 libre, une base de
développement (des comptes y sont créés) et un serveur lancé avec `BAHI27_ANNUAIRE_ACTIF=false`. Les
deux variables `BAHI27_ADMIN_…` du serveur doivent aussi être définies dans le terminal des tests.

**Ajouter une page** : le fichier dans `src/pages`, sa route dans `src/routes.tsx`, son entrée de menu dans
`src/composants/sections.ts`, ses textes dans `src/textes` avec les mots de `docs/vocabulaire.md`.
Une page de détail utilise `PageDetail`, `BoiteEtape` et `SectionDetail` (décision 013).
