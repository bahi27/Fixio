import { describe, expect, it } from 'vitest';
import { chercherMetiers, iconeCategorie } from './metiers';

const metiers = {
  categories: [
    { id: 1, nom: 'Plomberie' },
    { id: 2, nom: 'Électricité' },
    { id: 3, nom: 'Serrurerie' },
  ],
  specialites: [
    { id: 4, categorieId: 1, nom: 'Fuite d’eau' },
    { id: 5, categorieId: 2, nom: 'Tableau électrique' },
    { id: 10, categorieId: 3, nom: 'Ouverture de porte' },
  ],
};

const noms = (texte: string) => chercherMetiers(metiers, texte).map(({ nom }) => nom);

describe('recherche d’un métier', () => {
  it('trouve le métier à partir du nom de l’artisan', () => {
    expect(noms('plombier')).toEqual(['Fuite d’eau']);
    expect(noms('Serrurier')).toEqual(['Ouverture de porte']);
    expect(noms('electricien')).toEqual(['Tableau électrique']);
  });

  it('classe d’abord les métiers qui répondent à plusieurs mots', () => {
    expect(noms('tableau porte electrique')).toEqual(['Tableau électrique', 'Ouverture de porte']);
    expect(noms('porte tableau electrique')).toEqual(['Tableau électrique', 'Ouverture de porte']);
  });

  it('propose tout le catalogue sans texte, et rien pour un mot inconnu', () => {
    expect(noms('  ')).toHaveLength(3);
    expect(noms('jardinier')).toEqual([]);
  });

  it('donne une icône d’après le nom de la catégorie, et une icône neutre sinon', () => {
    expect(iconeCategorie('Électricité')).toBe('electricite');
    expect(iconeCategorie('Bricolage')).toBe('outil');
  });

  it.each([
    ['Chauffage', 'chauffage'],
    ['Électroménager', 'electromenager'],
    ['Vitrerie', 'vitrerie'],
    ['Carrelage et sols', 'carrelage'],
    ['Toiture', 'toiture'],
    ['Jardinage', 'jardinage'],
    ['Nettoyage', 'nettoyage'],
    ['Informatique', 'informatique'],
    ['Déménagement', 'demenagement'],
  ])('donne à %s sa propre icône', (nom, icone) => {
    expect(iconeCategorie(nom)).toBe(icone);
  });
});
