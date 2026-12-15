import { useQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router-dom';
import type { Cote } from '../api/echanges';
import { confirmerFinPaiement, lirePaiement, payerMission } from '../api/paiements';
import type { Mission, Paiement, PaiementDeLaMission } from '../api/schemas';
import { formaterDate, formaterPrix } from '../format';
import { textes } from '../textes';
import { Action, ActionConfirmee } from './Action';
import { useAnnoncer } from './annonce';
import { Details } from './Details';
import { Statut } from './Statut';

const { paiement: t } = textes;
/** Après le retour du prestataire, la page relit l'état jusqu'à la confirmation. */
const RELECTURE_MS = 3000;

/** Paiement de la mission : rien quand le paiement en ligne est désactivé et que rien n'a été payé. */
export function BlocPaiement({ cote, mission }: { cote: Cote; mission: Mission }) {
  const [parametres] = useSearchParams();
  const retour = parametres.get('paiement') === 'retour';
  const { data } = useQuery({
    queryKey: ['paiement', cote, mission.id],
    queryFn: () => lirePaiement(cote, mission.id),
    refetchInterval: (requete) =>
      retour && requete.state.data?.paiement?.statut === 'EN_ATTENTE' ? RELECTURE_MS : false,
  });
  if (!data || (!data.enLigne && !data.paiement)) return null;
  return (
    <section aria-labelledby="titre-paiement">
      <h2 id="titre-paiement">{t.titre}</h2>
      <Etat cote={cote} mission={mission} paiement={data.paiement} />
      <Versement cote={cote} suivi={data} />
    </section>
  );
}

interface Proprietes {
  cote: Cote;
  mission: Mission;
  paiement: Paiement | null;
}

function Etat({ cote, mission, paiement }: Proprietes) {
  const messages = cote === 'clients' ? t.client : t.artisan;
  const ouverte = mission.statut === 'PLANIFIEE' || mission.statut === 'EN_COURS';
  if (!paiement || paiement.statut === 'EN_ATTENTE') {
    if (!ouverte) return null;
    if (paiement) return <p role="status">{t.attente}</p>;
    return cote === 'clients' ? <Payer mission={mission} /> : <p>{messages.aPayer}</p>;
  }
  return (
    <>
      <Statut valeur={paiement.statut} />
      <p>{paiement.litige ? t.litige : messages[paiement.statut]}</p>
      <Details lignes={lignes(paiement)} />
      {cote === 'clients' && <Confirmation mission={mission} paiement={paiement} />}
    </>
  );
}

/** Versement à l'artisan ; avant la libération, prévient seulement si son compte n'est pas actif. */
function Versement({ cote, suivi }: { cote: Cote; suivi: PaiementDeLaMission }) {
  const { versement, enLigne, compteArtisanActif, paiement } = suivi;
  const client = cote === 'clients';
  const attendu = enLigne && !compteArtisanActif && paiement?.statut !== 'REMBOURSE';
  if (!versement && !attendu) return null;
  const inactif = client ? t.compteInactifClient : t.compteInactifArtisan;
  const textesVersement = client ? t.versementClient : t.versementArtisan;
  return (
    <>
      <p>{versement ? textesVersement[versement] : inactif}</p>
      {!client && !compteArtisanActif && attendu && versement !== 'EFFECTUE' && (
        <Link to="/artisan/versements">{t.activerCompte}</Link>
      )}
    </>
  );
}

function lignes(paiement: Paiement): [string, string][] {
  const resultat: [string, string][] = [[t.montant, formaterPrix(paiement.montantCentimes)]];
  if (paiement.payeLe) resultat.push([t.payeLe, formaterDate(paiement.payeLe)]);
  if (paiement.clotureLe) resultat.push([t.clotureLe, formaterDate(paiement.clotureLe)]);
  return resultat;
}

/** Le prestataire affiche sa propre page ; en simulation, le paiement revient déjà reçu. */
function Payer({ mission }: { mission: Mission }) {
  const annoncer = useAnnoncer();
  const payer = async () => {
    const session = await payerMission(mission.id);
    if (session.payee) annoncer(t.recu);
    else window.location.assign(session.url);
  };
  return (
    <>
      <p>{t.client.aPayer}</p>
      <p className="discret">{t.aide}</p>
      <Action libelle={t.payer(formaterPrix(mission.prixFinalCentimes))} action={payer} />
    </>
  );
}

function Confirmation({ mission, paiement }: { mission: Mission; paiement: Paiement }) {
  if (mission.statut !== 'TERMINEE' || paiement.statut !== 'PAYE' || paiement.litige) return null;
  return (
    <ActionConfirmee
      libelle={t.confirmer}
      titre={t.confirmerTitre}
      texte={t.confirmerTexte}
      action={() => confirmerFinPaiement(mission.id)}
      reussite={t.confirme}
    />
  );
}
