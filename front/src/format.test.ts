import { describe, expect, it } from 'vitest';
import {
  formaterBudget,
  formaterDuree,
  formaterPrix,
  jourDans,
  lireEuros,
  lireNombre,
  versInstant,
} from './format';

describe('montants', () => {
  it.each([
    ['120', 12000],
    ['120,5', 12050],
    ['120.50', 12050],
    ['1 250,99 €', 125099],
    ['0,29', 29],
    ['19,99', 1999],
  ])('lit « %s »', (texte, centimes) => expect(lireEuros(texte)).toBe(centimes));

  it.each(['', 'cent', '-5', '1,234', '1,2,3', '12345678'])('refuse « %s »', (texte) =>
    expect(lireEuros(texte)).toBeNull(),
  );

  it('écrit un budget unique, une ancienne fourchette, ou son absence', () => {
    expect(formaterBudget(12_000, 12_000, 'libre')).toBe(formaterPrix(12_000).replace(',00', ''));
    expect(formaterBudget(8_000, 15_000, 'libre')).toContain('–');
    expect(formaterBudget(null, null, 'libre')).toBe('libre');
  });

  it('écrit les centimes en euros', () => {
    expect(formaterPrix(125050).replace(/\s/g, ' ')).toBe('1 250,50 €');
  });
});

it.each([
  ['2,5', 2.5],
  ['3', 3],
  ['-1', null],
  ['deux', null],
])('lit le nombre « %s »', (texte, nombre) => expect(lireNombre(texte)).toBe(nombre));

describe('dates', () => {
  it('garde le jour choisi dans le fuseau de la personne', () => {
    const instant = versInstant('2030-06-15', '12:00');
    expect(new Date(instant ?? '').getDate()).toBe(15);
  });

  it('refuse une date illisible', () => expect(versInstant('', '12:00')).toBeNull());

  it('donne le jour au format des champs date', () => {
    expect(jourDans(0)).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    expect(jourDans(2) > jourDans(1)).toBe(true);
  });
});

it('écrit une durée en heures et minutes', () => {
  expect([0.5, 1, 1.5, 2.25].map(formaterDuree)).toEqual(['30 min', '1 h', '1 h 30', '2 h 15']);
});
