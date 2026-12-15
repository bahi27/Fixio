import { Link } from 'react-router-dom';
import { lirePaiementsArtisan } from '../api/paiements';
import type { Paiement } from '../api/schemas';
import { Details } from '../composants/Details';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { identifierParMission, useListePaginee } from '../composants/listePaginee';
import { LienVers } from '../composants/SuiteListeVide';

const { paiement: t } = textes;

/** Paiements des missions de l'artisan : montant, état, dates ; rien sur le client. */
export function MesPaiements() {
  const requete = useListePaginee(['mes-paiements'], (page) =>
    lirePaiementsArtisan(page).then(identifierParMission),
  );
  return (
    <PageDeSection>
      <Liste
        requete={requete}
        vide={t.vide}
        siVide={<LienVers chemin="/artisan/missions" texte={textes.versements.voirMissions} />}
      >
        {(paiement) => <Fiche paiement={paiement} />}
      </Liste>
    </PageDeSection>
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
