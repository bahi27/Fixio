// @vitest-environment node
/// <reference types="node" />
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect, test } from 'vitest';

const RACINE = resolve(import.meta.dirname, '../../..');
/** Écrit en deux morceaux pour que ce fichier ne se signale pas lui-même. */
const ANCIEN_NOM = new RegExp(['fix', 'io'].join(''), 'i');
const git = (...arguments_: string[]) =>
  execFileSync('git', arguments_, { cwd: RACINE, encoding: 'utf8' }).split('\0').filter(Boolean);

test('l’ancien nom de l’application n’apparaît dans aucun fichier du dépôt', () => {
  const fichiers = git('ls-files', '-z', '--cached', '--others', '--exclude-standard');
  const fautifs = fichiers.filter(
    (chemin) => ANCIEN_NOM.test(chemin) || ANCIEN_NOM.test(lireSiPresent(chemin)),
  );
  expect(fichiers.length).toBeGreaterThan(100);
  expect(fautifs).toEqual([]);
});

/** Un fichier supprimé mais pas encore validé figure toujours dans la liste de Git. */
function lireSiPresent(chemin: string): string {
  try {
    return readFileSync(resolve(RACINE, chemin), 'utf8');
  } catch {
    return '';
  }
}
