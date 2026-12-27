import type { Metiers } from '../api/metiers';
import { textes } from '../textes';
import { ChampListe } from './Champ';
import { metiersGeneraux, nomCategorie } from './metiers';

interface Proprietes {
  etiquette: string;
  aide?: string;
  metiers: Metiers;
  /** Métiers à ne plus proposer. */
  exclus?: number[];
  /** Métier choisi d'avance, par exemple depuis la recherche. */
  choisi?: string;
  /** Catégorie choisie sur l'accueil : son métier général est présélectionné. */
  domaine?: number;
}

/** Un métier général par catégorie : le niveau précis n'est plus demandé. */
export function ChampMetier({ etiquette, aide, metiers, exclus = [], ...choix }: Proprietes) {
  const generaux = metiersGeneraux(metiers).filter(({ id }) => !exclus.includes(id));
  const duDomaine = generaux.find(({ categorieId }) => categorieId === choix.domaine);
  return (
    <ChampListe
      nom="specialiteId"
      etiquette={etiquette}
      aide={aide}
      defaultValue={choix.choisi || String(duDomaine?.id ?? '')}
    >
      <option value="">{textes.commun.choisir}</option>
      {generaux.map((specialite) => (
        <option key={specialite.id} value={specialite.id}>
          {nomCategorie(metiers, specialite)}
        </option>
      ))}
    </ChampListe>
  );
}
