import { creerAdresse } from './compte';
import type { NouvelleAdresse } from './compte';
import { ajouterPhoto, creerDemande, publierDemande } from './demandes';
import type { NouvelleDemande } from './demandes';

export interface Saisie {
  besoin: Omit<NouvelleDemande, 'adresseId'>;
  adresse: number | NouvelleAdresse;
  photos: File[];
}

export interface Resultat {
  id: number;
  publiee: boolean;
  photosRefusees: string[];
}

/** Adresse déjà créée lors d'un essai précédent : un nouvel essai ne la crée pas en double. */
export type AdressesCreees = Map<string, number>;

/**
 * Crée le brouillon, y joint les photos, puis le publie si la personne le veut. Une fois le brouillon créé, rien n'échoue
 * plus : la personne continue depuis le brouillon au lieu de tout ressaisir.
 */
export async function creerDepuisSaisie(
  saisie: Saisie,
  creees: AdressesCreees,
  publier = true,
): Promise<Resultat> {
  const adresseId = await trouverAdresse(saisie.adresse, creees);
  const { id } = await creerDemande({ ...saisie.besoin, adresseId });
  const photosRefusees = await envoyerPhotos(id, saisie.photos);
  const publiee = publier && photosRefusees.length === 0 && (await reussit(publierDemande(id)));
  return { id, publiee, photosRefusees };
}

async function trouverAdresse(
  adresse: number | NouvelleAdresse,
  creees: AdressesCreees,
): Promise<number> {
  if (typeof adresse === 'number') return adresse;
  const cle = JSON.stringify(adresse);
  const id = creees.get(cle) ?? (await creerAdresse(adresse)).id;
  creees.set(cle, id);
  return id;
}

/** Une photo après l'autre, pour garder l'ordre choisi. Renvoie les noms des photos refusées. */
async function envoyerPhotos(demandeId: number, photos: File[]): Promise<string[]> {
  const refusees: string[] = [];
  for (const photo of photos) {
    if (!(await reussit(ajouterPhoto(demandeId, photo)))) refusees.push(photo.name);
  }
  return refusees;
}

const reussit = (envoi: Promise<unknown>) =>
  envoi.then(
    () => true,
    () => false,
  );
