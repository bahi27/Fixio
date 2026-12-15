import { annulerMissionAdmin, lireMissionsAdmin } from '../api/admin';
import type { MissionAdmin } from '../api/schemas';
import { ActionMotif } from '../composants/ActionMotif';
import { Details } from '../composants/Details';
import { FiltreChoix, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { admin, missionsAdmin: t, statuts } = textes;
const CRITERES = ['statut'] as const;
const STATUTS = (['PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'] as const).map(
  (s) => [s, statuts[s]] as const,
);

export function AdminMissions() {
  const requete = useListeFiltree('missions-admin', CRITERES, lireMissionsAdmin);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="statut" etiquette={admin.statut} options={STATUTS} />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(mission) => <FicheMission mission={mission} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheMission({ mission }: { mission: MissionAdmin }) {
  const active = mission.statut === 'PLANIFIEE' || mission.statut === 'EN_COURS';
  return (
    <article className="offre">
      <h2>{t.numero(mission.id)}</h2>
      <Statut valeur={mission.statut} />
      <Details lignes={lignes(mission)} />
      {active && <Annulation id={mission.id} />}
    </article>
  );
}

function lignes(mission: MissionAdmin): [string, string][] {
  const date = mission.datePlanifiee ? formaterDate(mission.datePlanifiee) : t.nonPlanifiee;
  const resultat: [string, string][] = [
    [t.prix, formaterPrix(mission.prixFinalCentimes)],
    [t.ville, mission.ville],
    [t.datePlanifiee, date],
    [admin.creeLe, formaterDate(mission.creeLe)],
  ];
  if (mission.motifAnnulation) resultat.push([t.motif, mission.motifAnnulation]);
  return resultat;
}

function Annulation({ id }: { id: number }) {
  return (
    <ActionMotif
      libelle={t.annuler}
      nomComplet={t.annulerNom(id)}
      titre={t.annulerTitre(id)}
      texte={t.annulerTexte}
      etiquette={t.motifSaisie}
      obligatoire
      apparence="danger"
      action={(motif) => annulerMissionAdmin(id, motif ?? '')}
      reussite={t.annulee(id)}
    />
  );
}
