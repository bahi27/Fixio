import type { ReactNode } from 'react';
import type { Mission, MissionClient } from '../api/schemas';
import { formaterDate, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { Details } from './Details';

const { missions: t, detail } = textes;

export interface Contact {
  mission: Mission;
  adresse: MissionClient['adresse'];
  /** L'autre personne : « Artisan » pour un client, « Client » pour un artisan. */
  role: string;
  nom: string | null;
  telephone: string | null;
}

/** Prix, date et interlocuteur : l'essentiel de toute mission. */
export const reperesMission = ({ mission, role, nom }: Contact): [string, ReactNode][] => [
  [detail.prix, formaterPrixCourt(mission.prixFinalCentimes)],
  [detail.date, mission.datePlanifiee ? formaterDate(mission.datePlanifiee) : detail.aFixer],
  [role, nom ?? t.nonAffiche],
];

/** Coordonnées pendant la mission seulement ; le serveur ne les envoie plus ensuite. */
export function ResumeMission({ mission, adresse, role, nom, telephone }: Contact) {
  return (
    <>
      <Details
        lignes={[
          [role, nom ?? t.nonAffiche],
          [t.telephone, adresse ? <Telephone numero={telephone} /> : t.nonAffiche],
          [t.adresse, adresse ? formaterAdresse(adresse) : mission.ville],
        ]}
      />
      {!adresse && <p className="discret">{t.coordonneesMasquees}</p>}
    </>
  );
}

function Telephone({ numero }: { numero: string | null }) {
  if (!numero) return <>{t.telephoneAbsent}</>;
  return <a href={`tel:${numero.replace(/[^\d+]/g, '')}`}>{numero}</a>;
}

const formaterAdresse = ({ rue, codePostal, ville }: NonNullable<Contact['adresse']>) =>
  `${rue}, ${codePostal} ${ville}`;
