import { keepPreviousData, useQuery } from '@tanstack/react-query';
import type { Mission, Page as PageResultats } from '../api/schemas';
import { formaterDateHeure, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { Annonce, Vignette } from './Annonce';
import { Liste } from './Liste';
import { Page } from './Page';
import { usePage } from './parametres';
import { Statut } from './Statut';

const { missions: t } = textes;

interface Proprietes {
  /** Adresse des détails : `/missions` ou `/artisan/missions`. */
  chemin: string;
  lire: (page: number) => Promise<PageResultats<Mission>>;
  vide: string;
}

/** Même liste pour le client et pour l'artisan. */
export function ListeMissions({ chemin, lire, vide }: Proprietes) {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['missions', chemin, page],
    queryFn: () => lire(page),
    placeholderData: keepPreviousData,
  });
  return (
    <Page titre={t.titre}>
      <Liste requete={requete} vide={vide} grille>
        {(mission) => <CarteMission mission={mission} lien={`${chemin}/${mission.id}`} />}
      </Liste>
    </Page>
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
