import type { Cote } from '../api/echanges';
import { confirmerFinPaiement, payerMission } from '../api/paiements';
import type { Mission, Paiement, PaiementDeLaMission } from '../api/schemas';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { Action, ActionConfirmee } from './Action';
import { useAnnoncer } from './annonce';
import { Details } from './Details';
import { Statut } from './Statut';

const { paiement: t } = textes;

interface Proprietes {
  cote: Cote;
  suivi: PaiementDeLaMission;
}

/** Où en est l'argent de la mission. Les actions sont en haut de la page. */
export function BlocPaiement({ cote, suivi }: Proprietes) {
  const { paiement } = suivi;
  const recu = paiement && paiement.statut !== 'EN_ATTENTE';
  return (
    <>
      {recu ? <Recu cote={cote} paiement={paiement} /> : <NonRecu cote={cote} />}
      <Versement cote={cote} suivi={suivi} />
    </>
  );
}

function NonRecu({ cote }: { cote: Cote }) {
  if (cote === 'artisans') return <p>{t.artisan.aPayer}</p>;
  return (
    <>
      <p>{t.client.aPayer}</p>
      <p className="discret">{t.aide}</p>
    </>
  );
}

function Recu({ cote, paiement }: { cote: Cote; paiement: Paiement }) {
  const messages = cote === 'clients' ? t.client : t.artisan;
  const { statut } = paiement;
  return (
    <>
      <Statut valeur={statut} />
      <p>{paiement.litige || statut === 'EN_ATTENTE' ? t.litige : messages[statut]}</p>
      <Details lignes={lignes(paiement)} />
    </>
  );
}

/** Versement à l'artisan ; avant la fin confirmée, prévient seulement si son compte est inactif. */
function Versement({ cote, suivi }: Proprietes) {
  const { versement, enLigne, compteArtisanActif, paiement } = suivi;
  const client = cote === 'clients';
  if (versement) return <p>{(client ? t.versementClient : t.versementArtisan)[versement]}</p>;
  if (!enLigne || compteArtisanActif || paiement?.statut === 'REMBOURSE') return null;
  return <p>{client ? t.compteInactifClient : t.compteInactifArtisan}</p>;
}

function lignes(paiement: Paiement): [string, string][] {
  const resultat: [string, string][] = [[t.montant, formaterPrix(paiement.montantCentimes)]];
  if (paiement.payeLe) resultat.push([t.payeLe, formaterDate(paiement.payeLe)]);
  if (paiement.clotureLe) resultat.push([t.clotureLe, formaterDate(paiement.clotureLe)]);
  return resultat;
}

/** Le prestataire affiche sa propre page ; en simulation, le paiement revient déjà reçu. */
export function Payer({ mission }: { mission: Mission }) {
  const annoncer = useAnnoncer();
  const payer = async () => {
    const session = await payerMission(mission.id);
    if (session.payee) annoncer(t.recu);
    else window.location.assign(session.url);
  };
  return <Action libelle={t.payer(formaterPrix(mission.prixFinalCentimes))} action={payer} />;
}

export function Confirmation({ missionId }: { missionId: number }) {
  return (
    <ActionConfirmee
      libelle={t.confirmer}
      titre={t.confirmerTitre}
      texte={t.confirmerTexte}
      action={() => confirmerFinPaiement(missionId)}
      reussite={t.confirme}
    />
  );
}
