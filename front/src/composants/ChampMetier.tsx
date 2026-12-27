import { useState } from 'react';
import type { Metiers } from '../api/metiers';
import type { Specialite } from '../api/schemas';
import { textes } from '../textes';
import { Champ, ChampListe } from './Champ';
import { estAutre, metiersGeneraux, nomCategorie } from './metiers';

interface Proprietes {
  etiquette: string;
  /** Étiquette du champ qui apparaît quand le métier Autre est choisi. */
  precision: string;
  aide?: string;
  metiers: Metiers;
  /** Métiers à ne plus proposer. */
  exclus?: number[];
  /** Métier choisi d'avance, par exemple depuis la recherche. */
  choisi?: string;
  /** Catégorie choisie sur l'accueil : son métier général est présélectionné. */
  domaine?: number;
}

/** Un métier général par catégorie ; Autre, en dernier, demande de préciser. */
export function ChampMetier({ precision, metiers, exclus = [], ...autres }: Proprietes) {
  const generaux = metiersGeneraux(metiers).filter(({ id }) => !exclus.includes(id));
  const duDomaine = generaux.find(({ categorieId }) => categorieId === autres.domaine);
  const [valeur, setValeur] = useState(autres.choisi || String(duDomaine?.id ?? ''));
  const autre = generaux.find(estAutre);
  return (
    <>
      <Liste {...autres} {...{ metiers, generaux, valeur, setValeur }} />
      {autre && valeur === String(autre.id) && (
        <Champ nom="precisionMetier" etiquette={precision} maxLength={100} />
      )}
    </>
  );
}

interface Choix {
  etiquette: string;
  aide?: string;
  metiers: Metiers;
  generaux: Specialite[];
  valeur: string;
  setValeur: (valeur: string) => void;
}

function Liste({ etiquette, aide, metiers, generaux, valeur, setValeur }: Choix) {
  return (
    <ChampListe
      nom="specialiteId"
      etiquette={etiquette}
      aide={aide}
      value={valeur}
      onChange={(evenement) => setValeur(evenement.target.value)}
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
