import { Fragment } from 'react';
import { useQuery } from '@tanstack/react-query';
import { lireMessages } from '../api/echanges';
import type { Cote } from '../api/echanges';
import type { Message, Mission } from '../api/schemas';
import { formaterDateHeure, formaterHeure, formaterJour } from '../format';
import { textes } from '../textes';
import { Avatar } from './Avatar';
import { EcritureMessage } from './EcritureMessage';
import { EtatVide } from './Liste';
import { Donnees } from './Donnees';
import { ActionsMessage } from './MenuMessage';
import { missionOuverte } from './prochaineEtape';
import { useSectionVisee } from './useSectionVisee';

const { conversation: t } = textes;

interface Proprietes {
  cote: Cote;
  mission: Mission;
  /** Nom de l'autre participant, ou son rôle quand le serveur ne l'envoie pas. */
  autre: string;
  photo: string | null;
}

/** Derniers messages de la mission, en bulles du plus ancien au plus récent, relus chaque minute. */
export function Conversation({ cote, mission, autre, photo }: Proprietes) {
  const requete = useQuery({
    queryKey: ['messages', cote, mission.id],
    queryFn: () => lireMessages(cote, mission.id, 0),
    refetchInterval: 60_000,
  });
  return (
    <section className="carte conversation" id="messages" aria-labelledby="titre-messages">
      <EnTete autre={autre} photo={photo} />
      <Donnees requete={requete}>
        {(page) => <Fil messages={page.elements} {...{ cote, mission, autre }} />}
      </Donnees>
      {missionOuverte(mission) ? (
        <EcritureMessage cote={cote} missionId={mission.id} autre={autre} />
      ) : (
        <p className="discret conversation-close">{t.close}</p>
      )}
    </section>
  );
}

/** Une notification de message mène ici (`#messages`) : le titre reçoit alors la lecture. */
function EnTete({ autre, photo }: Pick<Proprietes, 'autre' | 'photo'>) {
  return (
    <div className="conversation-entete">
      <Avatar nom={autre} photo={photo} />
      <h2 id="titre-messages" ref={useSectionVisee('messages')} tabIndex={-1}>
        <span className="visuellement-cache">{t.avec}</span>
        {autre}
      </h2>
    </div>
  );
}

function Fil({ messages, ...contexte }: Omit<Proprietes, 'photo'> & { messages: Message[] }) {
  if (messages.length === 0) return <EtatVide texte={t.vide} />;
  const dansLOrdre = [...messages].reverse();
  return (
    <ol className="fil-messages">
      {dansLOrdre.map((message, rang) => (
        <Fragment key={message.id}>
          {nouveauJour(dansLOrdre, rang) && (
            <li className="fil-jour">{formaterJour(message.creeLe)}</li>
          )}
          <li className={message.deMoi ? 'message message-moi' : 'message'}>
            <Bulle message={message} {...contexte} />
          </li>
        </Fragment>
      ))}
    </ol>
  );
}

const jourDe = (iso: string) => new Date(iso).toDateString();

const nouveauJour = (messages: Message[], rang: number) =>
  rang === 0 || jourDe(messages[rang - 1]?.creeLe ?? '') !== jourDe(messages[rang]?.creeLe ?? '');

function Bulle({
  message,
  cote,
  mission,
  autre,
}: Omit<Proprietes, 'photo'> & { message: Message }) {
  return (
    <>
      <p className="bulle texte-libre">
        <span className="visuellement-cache">{message.deMoi ? t.moi : autre} : </span>
        {texteDe(message)}
      </p>
      <div className="message-pied">
        <time dateTime={message.creeLe}>{formaterHeure(message.creeLe)}</time>
        <ActionsMessage {...{ message, cote }} missionId={mission.id} date={dateDe(message)} />
      </div>
    </>
  );
}

const dateDe = (message: Message) => formaterDateHeure(message.creeLe);

function texteDe(message: Message) {
  if (message.masque) return <em>{t.masque}</em>;
  return message.supprime ? <em>{t.supprime}</em> : message.contenu;
}
