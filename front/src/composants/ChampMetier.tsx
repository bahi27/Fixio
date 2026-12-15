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
}

export function ChampMetier({ etiquette, aide, metiers, exclus = [], choisi = '' }: Proprietes) {
  const proposes = metiers.specialites.filter(({ id }) => !exclus.includes(id));
  return (
    <ChampListe nom="specialiteId" etiquette={etiquette} aide={aide} defaultValue={choisi}>
      <option value="">{textes.commun.choisir}</option>
      {metiers.categories.map((categorie) => (
        <optgroup key={categorie.id} label={categorie.nom}>
          {proposes
            .filter(({ categorieId }) => categorieId === categorie.id)
            .map(({ id, nom }) => (
              <option key={id} value={id}>
                {nom}
              </option>
            ))}
        </optgroup>
      ))}
    </ChampListe>
  );
}
