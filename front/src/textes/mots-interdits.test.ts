import { expect, test } from 'vitest';
import { textes } from '.';
import { motsInterditsDans } from './mots-interdits';

/** Textes que seule l'administration lit, et pages légales : ils gardent leurs termes exacts. */
const HORS_CONTROLE = [
  'legal',
  'sections.admin',
  'admin',
  'comptes',
  'moderation',
  'offresAdmin',
  'missionsAdmin',
  'versementsAdmin',
  'paiementsAdmin',
  'journal',
  'avisAdmin',
  'messagesAdmin',
  // Formulaire d'inscription de l'artisan : seul endroit où le mot SIRET est permis.
  'profil.siret',
];

/** Les phrases à trous sont des fonctions : leur code source contient leur texte. */
function phrases(valeur: unknown, chemin: string): [string, string][] {
  if (HORS_CONTROLE.includes(chemin)) return [];
  if (typeof valeur === 'string' || typeof valeur === 'function') return [[chemin, String(valeur)]];
  return Object.entries(valeur ?? {}).flatMap(([cle, contenu]) =>
    phrases(contenu, chemin ? `${chemin}.${cle}` : cle),
  );
}

test('aucun mot technique dans les textes du visiteur, du client et de l’artisan', () => {
  const lues = phrases(textes, '');
  expect(lues.length).toBeGreaterThan(300);
  expect(lues.filter(([, phrase]) => motsInterditsDans(phrase).length > 0)).toEqual([]);
});

test('un mot interdit est reconnu entier, au pluriel et sans tenir compte des majuscules', () => {
  expect(motsInterditsDans('Vos jetons et le siret')).toEqual(['jetons', 'siret']);
  expect(motsInterditsDans('Un logo exceptionnel, un logement')).toEqual([]);
});

/** Le site ne contrôle pas l'assurance des artisans : il ne doit jamais laisser croire l'inverse. */
test('aucun texte ne dit qu’un artisan est assuré', () => {
  expect(
    phrases(textes, '').filter(([, phrase]) => /\bassurée?s?(?!\p{L})/iu.test(phrase)),
  ).toEqual([]);
});
