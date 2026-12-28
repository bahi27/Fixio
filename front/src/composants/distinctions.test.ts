import { describe, expect, it } from 'vitest';
import type { OffreRecue } from '../api/schemas';
import { distinctions } from './distinctions';

const offre = (id: number, prix: number, note: number, avis: number, statut = 'EN_ATTENTE') =>
  ({
    id,
    prixProposeCentimes: prix,
    statut,
    artisan: { noteMoyenne: note, nombreAvis: avis },
  }) as unknown as OffreRecue;

describe('distinctions', () => {
  it('donne « le moins cher » et « le mieux noté » à des offres différentes', () => {
    const resultat = distinctions([offre(1, 12000, 4.6, 18), offre(2, 13500, 4.9, 31)]);
    expect(resultat.get(1)).toEqual(['moinsCher']);
    expect(resultat.get(2)).toEqual(['mieuxNote']);
  });

  it('ne distingue rien avec une seule offre en attente', () => {
    expect(distinctions([offre(1, 12000, 4.6, 18), offre(2, 9000, 5, 3, 'REFUSEE')]).size).toBe(0);
  });

  it('ne départage pas une égalité de prix ni de note', () => {
    const resultat = distinctions([offre(1, 12000, 4.5, 2), offre(2, 12000, 4.5, 9)]);
    expect(resultat.size).toBe(0);
  });

  it('ignore la note d’un artisan qui n’a encore aucun avis', () => {
    const resultat = distinctions([offre(1, 12000, 0, 0), offre(2, 15000, 0, 0)]);
    expect(resultat.get(1)).toEqual(['moinsCher']);
    expect([...resultat.values()].flat()).not.toContain('mieuxNote');
  });
});
