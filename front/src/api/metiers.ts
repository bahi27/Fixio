import type { z } from 'zod';
import { appeler } from './client';
import { pageDe, schemaCategorie, schemaSpecialite } from './schemas';
import type { Categorie, Specialite } from './schemas';

export interface Metiers {
  categories: Categorie[];
  specialites: Specialite[];
}

export async function lireMetiers(): Promise<Metiers> {
  const [categories, specialites] = await Promise.all([
    lireTout('/api/categories', schemaCategorie),
    lireTout('/api/specialites', schemaSpecialite),
  ]);
  return { categories, specialites };
}

/** Le serveur limite une page à 50 : on lit la suite tant qu'il en reste. */
async function lireTout<T>(chemin: string, schema: z.ZodType<T>, page = 0): Promise<T[]> {
  const options = { schema: pageDe(schema) };
  const lu = await appeler('GET', `${chemin}?page=${page}&taille=50`, options);
  const reste = (page + 1) * lu.taille < lu.total;
  return reste ? [...lu.elements, ...(await lireTout(chemin, schema, page + 1))] : lu.elements;
}
