import { useRef } from 'react';
import { signalerMessage, supprimerMessage } from '../api/echanges';
import type { Cote } from '../api/echanges';
import type { Message } from '../api/schemas';
import { textes } from '../textes';
import { useFenetreConfirmation } from './Action';
import { Icone } from './Icone';
import { MenuDeroulant } from './MenuDeroulant';

const { conversation: t } = textes;

interface Proprietes {
  message: Message;
  cote: Cote;
  missionId: number;
  /** Date et heure du message : elle distingue les menus pour les lecteurs d'écran. */
  date: string;
}

/** On supprime ses propres messages, on signale ceux de l'autre : dans un petit menu « … ». */
export function ActionsMessage({ message, cote, missionId, date }: Proprietes) {
  if (message.supprime || message.masque) return null;
  if (!message.deMoi && message.signaleParMoi) {
    return <span className="discret">{t.dejaSignale}</span>;
  }
  return <MenuMessage date={date} confirmation={confirmationPour(message, cote, missionId)} />;
}

const confirmationPour = (message: Message, cote: Cote, missionId: number): Confirmation =>
  message.deMoi
    ? {
        libelle: t.supprimer,
        titre: t.supprimerTitre,
        texte: t.supprimerTexte,
        apparence: 'danger',
        action: () => supprimerMessage(cote, missionId, message.id),
        reussite: t.supprimeFait,
      }
    : {
        libelle: t.signaler,
        titre: t.signalerTitre,
        texte: t.signalerTexte,
        action: () => signalerMessage(cote, missionId, message.id),
        reussite: t.signale,
      };

type Confirmation = Parameters<typeof useFenetreConfirmation>[0];

/** La fenêtre de confirmation reste hors du menu : le menu se referme dès qu'on choisit. */
function MenuMessage({ date, confirmation }: { date: string; confirmation: Confirmation }) {
  const racine = useRef<HTMLDivElement>(null);
  const revenirAuMenu = () =>
    racine.current?.querySelector<HTMLElement>('.menu-deroulant-bouton')?.focus();
  const { ouvrir, fenetre } = useFenetreConfirmation(confirmation, revenirAuMenu);
  return (
    <div ref={racine} className="message-actions">
      <MenuDeroulant libelle={t.actions(date)} bouton={<Icone nom="points" />}>
        <button type="button" role="menuitem" onClick={ouvrir}>
          {confirmation.libelle}
        </button>
      </MenuDeroulant>
      {fenetre}
    </div>
  );
}
