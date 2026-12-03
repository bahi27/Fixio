import type { Mission, MissionClient } from '../api/schemas';
import { formaterDateHeure, formaterPrix } from '../format';
import { textes } from '../textes';
import { Details } from './Details';
import { Statut } from './Statut';

const { missions: t } = textes;

interface Proprietes {
  mission: Mission;
  adresse: MissionClient['adresse'];
  /** L'autre personne : « Artisan » pour un client, « Client » pour un artisan. */
  role: string;
  nom: string | null;
  telephone: string | null;
}

/** Informations et avancement d'une mission, communs aux deux participants. */
export function FicheMission({ mission, adresse, role, nom, telephone }: Proprietes) {
  return (
    <>
      <Statut valeur={mission.statut} />
      <section>
        <Details
          lignes={[
            [t.prix, formaterPrix(mission.prixFinalCentimes)],
            [role, nom ?? t.nonAffiche],
            [t.telephone, adresse ? <Telephone numero={telephone} /> : t.nonAffiche],
            [t.adresse, adresse ? formaterAdresse(adresse) : mission.ville],
          ]}
        />
        {!adresse && <p className="discret">{t.coordonneesMasquees}</p>}
      </section>
      <Avancement mission={mission} />
    </>
  );
}

function Telephone({ numero }: { numero: string | null }) {
  if (!numero) return <>{t.telephoneAbsent}</>;
  return <a href={`tel:${numero.replace(/[^\d+]/g, '')}`}>{numero}</a>;
}

function formaterAdresse({ rue, codePostal, ville }: NonNullable<Proprietes['adresse']>): string {
  return `${rue}, ${codePostal} ${ville}`;
}

function Avancement({ mission }: { mission: Mission }) {
  const annulee = mission.statut === 'ANNULEE';
  return (
    <section>
      <h2>{t.avancement}</h2>
      <ol className="avancement">
        {etapes(mission, annulee).map(([nom, date]) => (
          <li key={nom} className={date ? 'fait' : undefined}>
            <strong>{nom}</strong>
            {date ? formaterDateHeure(date) : annulee ? t.sansSuite : t.aVenir}
          </li>
        ))}
      </ol>
    </section>
  );
}

/** Une mission annulée porte aussi une date de fin : ce n'est pas une intervention terminée. */
function etapes(mission: Mission, annulee: boolean): [string, string | null][] {
  return [
    [t.etapes.creee, mission.creeLe],
    [t.etapes.planifiee, mission.datePlanifiee],
    [t.etapes.debut, mission.dateDebut],
    [t.etapes.fin, annulee ? null : mission.dateFin],
  ];
}
