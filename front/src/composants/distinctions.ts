import type { OffreRecue } from '../api/schemas';

export type Distinction = 'moinsCher' | 'mieuxNote';

/**
 * « Le moins cher » et « Le mieux noté », calculés sur les offres en attente. Rien sous 2 offres, et
 * rien en cas d'égalité : on ne départage pas au hasard. Une note sans avis ne compte pas.
 */
export function distinctions(offres: OffreRecue[]): Map<number, Distinction[]> {
  const enAttente = offres.filter((offre) => offre.statut === 'EN_ATTENTE');
  const resultat = new Map<number, Distinction[]>();
  if (enAttente.length < 2) return resultat;
  const ajouter = (id: number | undefined, distinction: Distinction) => {
    if (id !== undefined) resultat.set(id, [...(resultat.get(id) ?? []), distinction]);
  };
  ajouter(
    seulMeilleur(enAttente, (offre) => -offre.prixProposeCentimes),
    'moinsCher',
  );
  const notees = enAttente.filter((offre) => (offre.artisan?.nombreAvis ?? 0) > 0);
  ajouter(
    seulMeilleur(notees, (offre) => offre.artisan?.noteMoyenne ?? 0),
    'mieuxNote',
  );
  return resultat;
}

/** L'offre qui a la plus grande valeur, si elle est seule à l'avoir. */
function seulMeilleur(offres: OffreRecue[], valeur: (offre: OffreRecue) => number) {
  if (offres.length === 0) return undefined;
  const meilleure = Math.max(...offres.map(valeur));
  const gagnantes = offres.filter((offre) => valeur(offre) === meilleure);
  return gagnantes.length === 1 ? gagnantes[0]?.id : undefined;
}
