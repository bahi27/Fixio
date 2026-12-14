import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lirePaiementsArtisan } from '../api/paiements';
import type { Paiement } from '../api/schemas';
import { Details } from '../composants/Details';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';

const { paiement: t } = textes;

/** Paiements des missions de l'artisan : montant, état, dates ; rien sur le client. */
export function MesPaiements() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['mes-paiements', page],
    queryFn: () => lirePaiementsArtisan(page),
    placeholderData: keepPreviousData,
    /** Un paiement par mission : le numéro de la mission sert de clé de liste. */
    select: (resultat) => ({
      ...resultat,
      elements: resultat.elements.map((paiement) => ({ ...paiement, id: paiement.missionId })),
    }),
  });
  return (
    <Page titre={t.mesPaiements}>
      <Liste requete={requete} vide={t.vide}>
        {(paiement) => <Fiche paiement={paiement} />}
      </Liste>
    </Page>
  );
}

function Fiche({ paiement }: { paiement: Paiement }) {
  return (
    <article className="offre">
      <h2>
        <Link to={`/artisan/missions/${paiement.missionId}`}>{t.mission(paiement.missionId)}</Link>
      </h2>
      <Statut valeur={paiement.statut} />
      {paiement.litige && <p>{t.litige}</p>}
      <Details lignes={lignes(paiement)} />
    </article>
  );
}

function lignes(paiement: Paiement): [string, string][] {
  const resultat: [string, string][] = [[t.montant, formaterPrix(paiement.montantCentimes)]];
  if (paiement.payeLe) resultat.push([t.payeLe, formaterDate(paiement.payeLe)]);
  if (paiement.clotureLe) resultat.push([t.clotureLe, formaterDate(paiement.clotureLe)]);
  return resultat;
}
