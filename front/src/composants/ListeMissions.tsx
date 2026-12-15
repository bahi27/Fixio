import type { ReactNode } from 'react';
import type { Filtres } from '../api/client';
import type { Mission, Page as PageResultats } from '../api/schemas';
import { formaterDateHeure, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { Annonce, Vignette } from './Annonce';
import { ListeParStatut } from './ListeParStatut';
import { Statut } from './Statut';

const { missions: t } = textes;
const STATUTS = ['PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'] as const;

interface Proprietes {
  /** Adresse des détails : `/missions` ou `/artisan/missions`. */
  chemin: string;
  lire: (filtres: Filtres, page: number) => Promise<PageResultats<Mission>>;
  vide: string;
  siVide: ReactNode;
}

/** Même liste pour le client et pour l'artisan. */
export function ListeMissions({ chemin, lire, vide, siVide }: Proprietes) {
  return (
    <ListeParStatut cle={`missions ${chemin}`} {...{ chemin, lire, vide, siVide }} choix={STATUTS}>
      {(mission) => <CarteMission mission={mission} lien={`${chemin}/${mission.id}`} />}
    </ListeParStatut>
  );
}

/** La liste ne contient que les champs de la mission : ni titre ni photo, jamais de coordonnées. */
function CarteMission({ mission, lien }: { mission: Mission; lien: string }) {
  const { datePlanifiee } = mission;
  return (
    <Annonce
      titre={t.numero(mission.id)}
      lien={lien}
      vignette={<Vignette icone="missions" />}
      pastille={<Statut valeur={mission.statut} />}
      prix={formaterPrixCourt(mission.prixFinalCentimes)}
      infos={[
        ['lieu', mission.ville],
        ['calendrier', datePlanifiee ? t.prevueLe(formaterDateHeure(datePlanifiee)) : t.aPlanifier],
      ]}
    />
  );
}
