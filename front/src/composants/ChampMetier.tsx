import type { Metiers } from '../api/metiers';
import { textes } from '../textes';
import { ChampListe } from './Champ';

interface Proprietes {
  etiquette: string;
  aide?: string;
  metiers: Metiers;
  /** Métiers à ne plus proposer. */
  exclus?: number[];
  /** Métier choisi d'avance, par exemple depuis la recherche. */
  choisi?: string;
  /** Domaine choisi sur l'accueil : ses métiers viennent en premier, les autres restent possibles. */
  domaine?: number;
}

export function ChampMetier({ etiquette, aide, metiers, exclus = [], ...choix }: Proprietes) {
  const { choisi = '', domaine } = choix;
  const enAvant = metiers.categories.find(({ id }) => id === domaine);
  const autres = metiers.categories.filter((categorie) => categorie !== enAvant);
  const { choisir, choisirDans } = textes.commun;
  return (
    <ChampListe nom="specialiteId" etiquette={etiquette} aide={aide} defaultValue={choisi}>
      <option value="">{enAvant ? choisirDans(enAvant.nom) : choisir}</option>
      {(enAvant ? [enAvant, ...autres] : autres).map(({ id, nom }) => (
        <Categorie
          key={id}
          nom={nom}
          specialites={metiers.specialites.filter(
            (specialite) => specialite.categorieId === id && !exclus.includes(specialite.id),
          )}
        />
      ))}
    </ChampListe>
  );
}

const Categorie = ({ nom, specialites }: { nom: string; specialites: Metiers['specialites'] }) => (
  <optgroup label={nom}>
    {specialites.map((specialite) => (
      <option key={specialite.id} value={specialite.id}>
        {specialite.nom}
      </option>
    ))}
  </optgroup>
);
