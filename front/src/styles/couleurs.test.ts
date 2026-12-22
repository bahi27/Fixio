// @vitest-environment node
/// <reference types="node" />
import { readFileSync, readdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { expect, test } from 'vitest';

const SOURCES = resolve(import.meta.dirname, '..');
const COULEUR = /#(?:[0-9a-f]{3,4}|[0-9a-f]{6}|[0-9a-f]{8})\b|\brgba?\(|\bhsla?\(/i;
/** Les jetons, et les deux tests qui en vérifient les valeurs. */
const AUTORISES = ['styles/tokens.css', 'styles/couleurs.test.ts', 'tests/nomApplication.test.ts'];

test('aucune couleur n’est écrite en dur hors de tokens.css', () => {
  const fichiers = readdirSync(SOURCES, { recursive: true, withFileTypes: true })
    .filter((entree) => entree.isFile())
    .map((entree) => join(entree.parentPath, entree.name).slice(SOURCES.length + 1));
  const fautifs = fichiers.filter(
    (chemin) =>
      !AUTORISES.includes(chemin) && COULEUR.test(readFileSync(join(SOURCES, chemin), 'utf8')),
  );
  expect(fichiers).toContain('styles/tokens.css');
  expect(fautifs).toEqual([]);
});

const jetons = readFileSync(join(SOURCES, 'styles/tokens.css'), 'utf8');

test.each([
  ['marque', '#c2410c'],
  ['marque-survol', '#9a3412'],
  ['texte', '#1f2430'],
  ['texte-secondaire', '#5a5348'],
  ['fond', '#f7f5f2'],
  ['surface', '#ffffff'],
  ['teinte', '#fff1e8'],
  ['bordure', '#e4ded6'],
  ['succes', '#0f6b3a'],
  ['erreur', '#b3261e'],
  ['focus', '#f5b800'],
])('la couleur « %s » est celle de la charte', (nom, valeur) => {
  expect(jetons).toContain(`--couleur-${nom}: ${valeur};`);
});
