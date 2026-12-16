// @vitest-environment node
/// <reference types="node" />
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect, test } from 'vitest';
import { NOM_APPLICATION } from '../config/marque';

const RACINE = resolve(import.meta.dirname, '../../..');
/** Anciens noms, écrits en deux morceaux pour que ce fichier ne se signale pas lui-même. */
const ANCIENS_NOMS = [
  ['fix', 'io'],
  ['main', 'forte'],
  ['monsieur', '[ -]?clef'],
];
const ANCIEN_NOM = new RegExp(ANCIENS_NOMS.map((morceaux) => morceaux.join('')).join('|'), 'i');
const git = (...arguments_: string[]) =>
  execFileSync('git', arguments_, { cwd: RACINE, encoding: 'utf8' }).split('\0').filter(Boolean);

test('aucun ancien nom de l’application n’apparaît dans aucun fichier du dépôt', () => {
  const fichiers = git('ls-files', '-z', '--cached', '--others', '--exclude-standard');
  const fautifs = fichiers.filter(
    (chemin) => ANCIEN_NOM.test(chemin) || ANCIEN_NOM.test(lireSiPresent(chemin)),
  );
  expect(fichiers.length).toBeGreaterThan(100);
  expect(fautifs).toEqual([]);
});

test('le nom s’écrit exactement « Coup de Pro », le même sur le site et dans les e-mails', () => {
  const serveur = lireSiPresent('app/src/main/resources/application.yml');
  expect(NOM_APPLICATION).toBe('Coup de Pro');
  expect(serveur).toContain(`    nom: ${NOM_APPLICATION}\n`);
});

test('les courriels ont la même couleur de marque que le site', () => {
  const couleurs = lireSiPresent('front/src/styles/tokens.css');
  const courriel = lireSiPresent(
    'app/src/main/java/fr/bahi27/app/courriel/MiseEnPageCourriel.java',
  );
  expect(couleurs).toContain('--couleur-marque: #c2410c;');
  expect(courriel).toContain('COULEUR_MARQUE = "#C2410C"');
});

/** Un fichier supprimé mais pas encore validé figure toujours dans la liste de Git. */
function lireSiPresent(chemin: string): string {
  try {
    return readFileSync(resolve(RACINE, chemin), 'utf8');
  } catch {
    return '';
  }
}
