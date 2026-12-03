import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import type { Mission, Page as PageResultats } from '../api/schemas';
import { formaterDateHeure, formaterPrix } from '../format';
import { textes } from '../textes';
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
      <Liste requete={requete} vide={vide}>
        {(mission) => <Resume mission={mission} lien={`${chemin}/${mission.id}`} />}
      </Liste>
    </Page>
  );
}

function Resume({ mission, lien }: { mission: Mission; lien: string }) {
  const { datePlanifiee } = mission;
  return (
    <>
      <div className="ligne-titre">
        <h2>
          <Link to={lien}>{t.numero(mission.id)}</Link>
        </h2>
        <Statut valeur={mission.statut} />
      </div>
      <p>{`${mission.ville}, ${formaterPrix(mission.prixFinalCentimes)}`}</p>
      <p className="discret">
        {datePlanifiee ? t.prevueLe(formaterDateHeure(datePlanifiee)) : t.aPlanifier}
      </p>
    </>
  );
}
