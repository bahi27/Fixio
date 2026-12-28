import type { ReactNode } from 'react';
import type { Mission, MissionClient, MoyenPaiement } from '../api/schemas';
import { formaterHeure, formaterJour, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';
import { listeMoyens } from './PaiementDirect';

const { missions: t } = textes;

export interface Contact {
  mission: Mission;
  adresse: MissionClient['adresse'];
  /** L'autre participant : son nom, ou son rôle quand le serveur ne l'envoie pas. */
  nom: string;
  telephone: string | null;
  /** Moyens acceptés par l'artisan : le client seul les lit. */
  moyens?: MoyenPaiement[];
}

/** Quand, où, combien, et l'appel : les coordonnées pendant la mission seulement. */
export function ResumeMission({ contact, actions }: { contact: Contact; actions?: ReactNode }) {
  const { mission, adresse, nom, telephone } = contact;
  return (
    <aside className="carte resume-mission" aria-label={t.resume}>
      <ul className="resume-lignes">
        <Ligne icone="calendrier" titre={quand(mission)} detail={confirmation(mission)} />
        <Ligne icone="lieu" titre={adresse?.rue ?? mission.ville} detail={lieu(adresse)} />
        <Ligne
          icone="carte"
          titre={formaterPrixCourt(mission.prixFinalCentimes)}
          detail={aPayer(contact)}
        />
      </ul>
      {!adresse && <p className="discret">{t.coordonneesMasquees}</p>}
      {telephone && <Appeler nom={nom} numero={telephone} />}
      {actions && <div className="resume-actions">{actions}</div>}
    </aside>
  );
}

interface Proprietes {
  icone: NomIcone;
  titre: string;
  detail?: string | null;
}

const Ligne = ({ icone, titre, detail }: Proprietes) => (
  <li>
    <Icone nom={icone} />
    <span>
      <strong>{titre}</strong>
      {detail && <span className="discret">{detail}</span>}
    </span>
  </li>
);

const quand = ({ datePlanifiee: date }: Mission) =>
  date ? `${formaterJour(date)}, ${formaterHeure(date)}` : t.dateAFixer;

const confirmation = ({ datePlanifiee, statut }: Mission) =>
  datePlanifiee && statut === 'PLANIFIEE' ? t.rendezVousConfirme : null;

const lieu = (adresse: Contact['adresse']) =>
  adresse ? `${adresse.codePostal} ${adresse.ville}` : null;

const aPayer = ({ moyens, nom, mission }: Contact) =>
  moyens && mission.statut !== 'ANNULEE' ? t.aPayer(nom, listeMoyens(moyens)) : null;

/** Le bouton n'existe que si le serveur envoie le numéro ; le numéro reste lisible à côté. */
function Appeler({ nom, numero }: { nom: string; numero: string }) {
  return (
    <p className="appeler">
      <a className="bouton bouton-secondaire" href={`tel:${numero.replace(/[^\d+]/g, '')}`}>
        <Icone nom="telephone" />
        {t.appeler(nom)}
      </a>
      <span className="appeler-numero">{numero}</span>
    </p>
  );
}
