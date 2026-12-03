import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireDemandes } from '../api/demandes';
import type { Demande } from '../api/schemas';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { Statut } from '../composants/Statut';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { demandes } = textes;

export function MesDemandes() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['demandes', page],
    queryFn: () => lireDemandes(page),
    placeholderData: keepPreviousData,
  });
  return (
    <Page titre={demandes.titre}>
      <p>
        <Link to="/demandes/nouvelle" className="bouton bouton-principal">
          {demandes.nouvelle}
        </Link>
      </p>
      <Liste requete={requete} vide={demandes.vide}>
        {(demande) => <Resume demande={demande} />}
      </Liste>
    </Page>
  );
}

function Resume({ demande }: { demande: Demande }) {
  return (
    <>
      <div className="ligne-titre">
        <h2>
          <Link to={`/demandes/${demande.id}`}>{demande.titre}</Link>
        </h2>
        <Statut valeur={demande.statut} />
      </div>
      <p className="discret">{demandes.creeLe(formaterDate(demande.creeLe))}</p>
    </>
  );
}
