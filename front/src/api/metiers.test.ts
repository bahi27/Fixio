import { expect, it } from 'vitest';
import { fauxServeur } from '../tests/serveur';
import { lireMetiers } from './metiers';

it('lit toutes les pages du catalogue', async () => {
  const page = (page: number, id: number) => [
    200,
    { elements: [{ id, categorieId: 1, nom: `Métier ${id}` }], page, taille: 50, total: 51 },
  ];
  fauxServeur({
    'GET /api/categories?page=0&taille=50': [
      200,
      { elements: [{ id: 1, nom: 'Plomberie' }], page: 0, taille: 50, total: 1 },
    ],
    'GET /api/specialites?page=0&taille=50': page(0, 1) as [number, unknown],
    'GET /api/specialites?page=1&taille=50': page(1, 51) as [number, unknown],
  });
  const { categories, specialites } = await lireMetiers();
  expect(categories).toHaveLength(1);
  expect(specialites.map(({ id }) => id)).toEqual([1, 51]);
});
