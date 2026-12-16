import type { ReactNode } from 'react';
import type { Mission, MissionClient } from '../api/schemas';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { ResumeDetail } from './SectionDetail';

const { missions: t, detail } = textes;

export interface Contact {
  mission: Mission;
  adresse: MissionClient['adresse'];
  /** L'autre personne : « Artisan » pour un client, « Client » pour un artisan. */
  role: string;
  nom: string | null;
  telephone: string | null;
}

/** Coordonnées pendant la mission seulement ; le serveur ne les envoie plus ensuite. */
export function ResumeMission({ contact, actions }: { contact: Contact; actions?: ReactNode }) {
  const { mission, adresse, role, nom, telephone } = contact;
  return (
    <ResumeDetail
      lignes={[
        [detail.prix, formaterPrix(mission.prixFinalCentimes)],
        [detail.date, mission.datePlanifiee ? formaterDate(mission.datePlanifiee) : detail.aFixer],
        [role, nom ?? t.nonAffiche],
        [t.telephone, adresse ? <Telephone numero={telephone} /> : t.nonAffiche],
        [t.adresse, adresse ? formaterAdresse(adresse) : mission.ville],
      ]}
      note={!adresse && t.coordonneesMasquees}
      actions={actions}
    />
  );
}

function Telephone({ numero }: { numero: string | null }) {
  if (!numero) return <>{t.telephoneAbsent}</>;
  return <a href={`tel:${numero.replace(/[^\d+]/g, '')}`}>{numero}</a>;
}

const formaterAdresse = ({ rue, codePostal, ville }: NonNullable<Contact['adresse']>) =>
  `${rue}, ${codePostal} ${ville}`;

/** Type, ville et date, sous le titre. */
export const sousTitreMission = ({ ville, datePlanifiee }: Mission) => [
  t.detail,
  ville,
  datePlanifiee ? formaterDate(datePlanifiee) : t.aPlanifier,
];
