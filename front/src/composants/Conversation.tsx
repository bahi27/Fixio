import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { ecrireMessage, lireMessages, signalerMessage, supprimerMessage } from '../api/echanges';
import type { Cote } from '../api/echanges';
import type { Message, Mission } from '../api/schemas';
import { formaterDateHeure } from '../format';
import { texte } from '../regles';
import { textes } from '../textes';
import { EtatVide } from './Liste';
import { ActionConfirmee } from './Action';
import { ChampLong } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { missionOuverte } from './prochaineEtape';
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
  return (
    <div className="conversation">
      <Donnees requete={requete}>
        {(page) => <Fil messages={page.elements} {...{ cote, mission, autre }} />}
      </Donnees>
      {missionOuverte(mission) ? <Ecriture cote={cote} missionId={mission.id} /> : <p>{t.close}</p>}
    </div>
  );
}

function Fil({ messages, ...contexte }: Proprietes & { messages: Message[] }) {
  if (messages.length === 0) return <EtatVide texte={t.vide} />;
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
      <p className="texte-libre">{texteDe(message)}</p>
      <Actions message={message} cote={cote} missionId={mission.id} date={date} />
    </>
  );
}

function texteDe(message: Message) {
  if (message.masque) return <em>{t.masque}</em>;
  return message.supprime ? <em>{t.supprime}</em> : message.contenu;
}

/** On supprime ses propres messages, on signale ceux de l'autre. */
function Actions(proprietes: Signaler) {
  const { message } = proprietes;
  if (message.supprime || message.masque) return null;
  return message.deMoi ? <Suppression {...proprietes} /> : <Signalement {...proprietes} />;
}

function Suppression({ message, cote, missionId, date }: Signaler) {
  return (
    <ActionConfirmee
      libelle={t.supprimer}
      nomComplet={t.supprimerMessage(date)}
      apparence="discret"
      titre={t.supprimerTitre}
      texte={t.supprimerTexte}
      action={() => supprimerMessage(cote, missionId, message.id)}
      reussite={t.supprimeFait}
    />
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
