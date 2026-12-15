import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { ecrireMessage, lireMessages, signalerMessage } from '../api/echanges';
import type { Cote } from '../api/echanges';
import type { Message, Mission } from '../api/schemas';
import { formaterDateHeure } from '../format';
import { texte } from '../regles';
import { textes } from '../textes';
import { ActionConfirmee } from './Action';
import { ChampLong } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { conversation: t } = textes;
/** Le champ ne s'appelle pas « contenu » : c'est déjà l'identifiant de la zone principale. */
const schemaMessage = z.object({ message: texte(1000) });

interface Proprietes {
  cote: Cote;
  mission: Mission;
  /** Nom affiché pour l'autre participant : « Artisan » ou « Client ». */
  autre: string;
}

/** Derniers messages de la mission, du plus ancien au plus récent, relus chaque minute. */
export function Conversation({ cote, mission, autre }: Proprietes) {
  const requete = useQuery({
    queryKey: ['messages', cote, mission.id],
    queryFn: () => lireMessages(cote, mission.id, 0),
    refetchInterval: 60_000,
  });
  const ouverte = mission.statut === 'PLANIFIEE' || mission.statut === 'EN_COURS';
  return (
    <section aria-labelledby="titre-conversation" className="conversation">
      <h2 id="titre-conversation">{t.titre}</h2>
      <Donnees requete={requete}>
        {(page) => <Fil messages={page.elements} {...{ cote, mission, autre }} />}
      </Donnees>
      {ouverte ? <Ecriture cote={cote} missionId={mission.id} /> : <p>{t.close}</p>}
    </section>
  );
}

function Fil({ messages, ...contexte }: Proprietes & { messages: Message[] }) {
  if (messages.length === 0) return <p className="discret">{t.vide}</p>;
  return (
    <ol className="fil-messages">
      {[...messages].reverse().map((message) => (
        <li key={message.id} className={message.deMoi ? 'message message-moi' : 'message'}>
          <Bulle message={message} {...contexte} />
        </li>
      ))}
    </ol>
  );
}

function Bulle({ message, cote, mission, autre }: Proprietes & { message: Message }) {
  const date = formaterDateHeure(message.creeLe);
  return (
    <>
      <p className="message-entete">
        <strong>{message.deMoi ? t.moi : autre}</strong>{' '}
        <time dateTime={message.creeLe}>{date}</time>
      </p>
      <p className="texte-libre">{message.masque ? <em>{t.masque}</em> : message.contenu}</p>
      {!message.deMoi && !message.masque && (
        <Signalement message={message} cote={cote} missionId={mission.id} date={date} />
      )}
    </>
  );
}

interface Signaler {
  message: Message;
  cote: Cote;
  missionId: number;
  date: string;
}

function Signalement({ message, cote, missionId, date }: Signaler) {
  if (message.signaleParMoi) return <p className="discret">{t.dejaSignale}</p>;
  return (
    <ActionConfirmee
      libelle={t.signaler}
      nomComplet={t.signalerMessage(date)}
      apparence="discret"
      titre={t.signalerTitre}
      texte={t.signalerTexte}
      action={() => signalerMessage(cote, missionId, message.id)}
      reussite={t.signale}
    />
  );
}

/** Après l'envoi, le formulaire repart vide. */
function Ecriture({ cote, missionId }: { cote: Cote; missionId: number }) {
  const [envois, setEnvois] = useState(0);
  const etat = useFormulaire(schemaMessage, async ({ message }) => {
    await ecrireMessage(cote, missionId, message);
    setEnvois((nombre) => nombre + 1);
  });
  return (
    <Formulaire key={envois} etat={etat} envoi={t.envoyer} apparence="secondaire">
      <ChampLong nom="message" etiquette={t.champ} aide={t.aide} maxLength={1000} rows={3} />
    </Formulaire>
  );
}
