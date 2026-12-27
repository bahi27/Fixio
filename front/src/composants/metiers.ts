import { useQuery } from '@tanstack/react-query';
import { lireMetiers } from '../api/metiers';
import type { Metiers } from '../api/metiers';
import type { Specialite } from '../api/schemas';
import type { NomIcone } from './Icone';

/** Le catalogue change rarement : une lecture par heure suffit. */
export function useMetiers() {
  return useQuery({ queryKey: ['metiers'], queryFn: lireMetiers, staleTime: 3_600_000 });
}

/** Même domaine, aux accents et aux majuscules près. */
export const memeNom = (a: string, b: string) => normaliser(a) === normaliser(b);

/**
 * Un métier général s'affiche sous le nom de sa catégorie, même si elle a été renommée. La précision
 * écrite pour le métier Autre le remplace.
 */
export function nomMetier(
  metiers: Metiers | undefined,
  id: number,
  precision?: string | null,
): string {
  if (precision) return precision;
  const specialite = metiers?.specialites.find((candidate) => candidate.id === id);
  if (!metiers || !specialite) return '…';
  return specialite.generale ? nomCategorie(metiers, specialite) : specialite.nom;
}

/** Le métier Autre, ajouté par le serveur : il demande une précision et vient en dernier. */
export const estAutre = ({ generale, nom }: Specialite) => generale && nom === 'Autre';

/** Les choix proposés au client et à l'artisan : un métier général par catégorie, par nom. */
export function metiersGeneraux(metiers: Metiers): Specialite[] {
  const parNom = (a: Specialite, b: Specialite) =>
    Number(estAutre(a)) - Number(estAutre(b)) ||
    nomCategorie(metiers, a).localeCompare(nomCategorie(metiers, b), 'fr');
  return metiers.specialites.filter(({ generale }) => generale).sort(parNom);
}

const ICONES: [RegExp, NomIcone][] = [
  [/chauffage|radiateur|chaudiere/, 'chauffage'],
  [/electromenager|lave-|refrigerateur/, 'electromenager'],
  [/vitr|miroir/, 'vitrerie'],
  [/carrel|faience/, 'carrelage'],
  [/toit|gouttiere/, 'toiture'],
  [/jardin|haie|elagage|pelouse/, 'jardinage'],
  [/nettoy/, 'nettoyage'],
  [/informatique|ordinateur|wifi/, 'informatique'],
  [/demenag|meuble/, 'demenagement'],
  [/plomb|sanitaire|eau|chauffe/, 'plomberie'],
  [/electri/, 'electricite'],
  [/serrur|blindage/, 'serrurerie'],
  [/macon|mur|terrasse/, 'maconnerie'],
  [/peint|enduit/, 'peinture'],
  [/menuis|parquet|fenetre|porte/, 'menuiserie'],
];

/** Icône d'une catégorie, d'après son nom : le catalogue peut grandir sans casser l'affichage. */
export function iconeCategorie(nom: string): NomIcone {
  const simple = normaliser(nom);
  return ICONES.find(([motif]) => motif.test(simple))?.[1] ?? 'outil';
}

/** Icône du métier d'une demande : celle de sa catégorie. */
export function iconeMetier(metiers: Metiers | undefined, specialiteId: number): NomIcone {
  const specialite = metiers?.specialites.find(({ id }) => id === specialiteId);
  const categorie = metiers?.categories.find(({ id }) => id === specialite?.categorieId);
  return categorie ? iconeCategorie(categorie.nom) : 'outil';
}

export function nomCategorie(metiers: Metiers, specialite: Specialite): string {
  return metiers.categories.find(({ id }) => id === specialite.categorieId)?.nom ?? '';
}

/**
 * Métiers généraux qui répondent à une recherche libre. Chaque mot est réduit à ses cinq premières
 * lettres : « plombier » trouve « Plomberie ». Les métiers précis d'une catégorie comptent aussi :
 * « fuite » trouve « Plomberie ».
 */
export function chercherMetiers(metiers: Metiers, texte: string): Specialite[] {
  const racines = normaliser(texte)
    .split(/[^a-z]+/)
    .filter((mot) => mot.length >= 3)
    .map((mot) => mot.slice(0, 5));
  const generaux = metiersGeneraux(metiers);
  if (racines.length === 0) return generaux;
  const score = (general: Specialite) => {
    const cible = normaliser(motsDeLaCategorie(metiers, general));
    return racines.filter((racine) => cible.includes(racine)).length;
  };
  return generaux
    .map((specialite) => ({ specialite, points: score(specialite) }))
    .filter(({ points }) => points > 0)
    .sort((a, b) => b.points - a.points)
    .map(({ specialite }) => specialite);
}

function motsDeLaCategorie(metiers: Metiers, general: Specialite): string {
  const memeCategorie = metiers.specialites.filter((s) => s.categorieId === general.categorieId);
  return [nomCategorie(metiers, general), ...memeCategorie.map(({ nom }) => nom)].join(' ');
}

function normaliser(texte: string): string {
  return texte
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase();
}
