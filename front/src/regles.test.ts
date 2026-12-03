import { describe, expect, it } from 'vitest';
import type { z } from 'zod';
import { jourDans } from './format';
import * as regles from './regles';
import { textes } from './textes';

const { erreurs } = textes;
const message = (regle: z.ZodType, valeur: unknown) =>
  regle.safeParse(valeur).error?.issues[0]?.message;

describe('règles de saisie', () => {
  it.each([
    ['texte vide', regles.texte(10), '   ', erreurs.obligatoire],
    ['texte trop long', regles.texte(3), 'quatre', erreurs.tropLong(3)],
    ['choix absent', regles.choix, '', erreurs.obligatoire],
    ['prix nul', regles.euros, '0', erreurs.montant],
    ['prix illisible', regles.euros, 'cent', erreurs.montant],
    ['durée nulle', regles.heures, '0', erreurs.nombre],
    ['années négatives', regles.annees, '-1', erreurs.entierPositif],
    ['date passée', regles.jourFutur('12:00'), '2020-01-01', erreurs.dateFuture],
    ['date absente', regles.jourFutur('12:00'), '', erreurs.date],
    ['date et heure passées', regles.dateHeureFuture, '2020-01-01T10:00', erreurs.dateFuture],
    ['offre trop longue', regles.validiteOffre, jourDans(31), erreurs.validiteMax],
    ['e-mail', regles.email, 'camille', erreurs.email],
    ['SIRET', regles.siret, '123', erreurs.siret],
    ['mot de passe court', regles.nouveauMotDePasse, 'court', erreurs.motDePasseCourt],
    ['mot de passe long', regles.nouveauMotDePasse, 'é'.repeat(40), erreurs.motDePasseLong],
    ['espace final', regles.nouveauMotDePasse, 'assez long ici ', erreurs.motDePasseEspace],
  ])('refuse : %s', (_, regle, valeur, attendu) => expect(message(regle, valeur)).toBe(attendu));

  it('accepte et convertit', () => {
    expect(regles.choix.parse('12')).toBe(12);
    expect(regles.euros.parse('120,50')).toBe(12050);
    expect(regles.annees.parse('0')).toBe(0);
    expect(regles.siret.parse('732 829 320 00074')).toBe('73282932000074');
    expect(regles.texteFacultatif(10).parse('  ')).toBeNull();
    expect(message(regles.validiteOffre, jourDans(29))).toBeUndefined();
    expect(message(regles.validiteOffre, jourDans(0))).toBeUndefined();
  });
});
