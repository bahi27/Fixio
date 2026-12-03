import type { Metiers } from '../api/metiers';
import { textes } from '../textes';
import { ChampListe } from './Champ';

interface Proprietes {
  etiquette: string;
  metiers: Metiers;
  /** Métiers à ne plus proposer. */
  exclus?: number[];
}

export function ChampMetier({ etiquette, metiers, exclus = [] }: Proprietes) {
  const proposes = metiers.specialites.filter(({ id }) => !exclus.includes(id));
  return (
    <ChampListe nom="specialiteId" etiquette={etiquette} defaultValue="">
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
