import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireNotifications, marquerLue, toutMarquerLu } from '../api/echanges';
import type { Notification, Role } from '../api/schemas';
import { useSession } from '../auth/session';
import { Action } from '../composants/Action';
import { Avatar } from '../composants/Avatar';
import { Icone } from '../composants/Icone';
import type { NomIcone } from '../composants/Icone';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { phraseNotification } from '../composants/phraseNotification';
import { formaterHeure, formaterJourRelatif } from '../format';
import { textes } from '../textes';
import { LienVers } from '../composants/SuiteListeVide';

const { notifications: t } = textes;

/** Page où mène une notification ; chaque participant a ses propres routes. */
export function lienDe({ type, cibleId }: Notification, role: Role): string {
  if (type === 'NOUVELLE_DEMANDE') return `/artisan/demandes/${cibleId}`;
  if (type === 'NOUVELLE_OFFRE') return `/demandes/${cibleId}#offres`;
  if (type === 'NOUVEL_AVIS') return '/artisan/profil';
  const mission = role === 'ARTISAN' ? `/artisan/missions/${cibleId}` : `/missions/${cibleId}`;
  return type === 'NOUVEAU_MESSAGE' ? `${mission}#messages` : mission;
}

function useNotifications() {
  const page = usePage();
  return useQuery({ queryKey: ['notifications', page], queryFn: () => lireNotifications(page) });
}

/** Les plus récentes d'abord, rangées par jour : « Aujourd'hui », « Hier », « Samedi »… */
export function Notifications() {
  const requete = useNotifications();
  return (
    <Page
      titre={t.titre}
      classe="page-etroite page-notifications"
      action={requete.data?.total ? <ToutMarquerLu /> : undefined}
    >
      <Liste
        requete={requete}
        vide={t.vide}
        siVide={<LienVers chemin="/" texte={textes.commun.retourAccueil} />}
        groupe={({ creeLe }) => majuscule(formaterJourRelatif(creeLe))}
      >
        {(notification) => <Ligne notification={notification} />}
      </Liste>
      <TropDEmails />
    </Page>
  );
}

const TropDEmails = () => (
  <p className="discret trop-d-emails">
    {t.tropDEmails} <Link to="/compte#emails">{t.choisirEmails}</Link>
  </p>
);

const majuscule = (texte: string) => texte.charAt(0).toUpperCase() + texte.slice(1);

const ToutMarquerLu = () => (
  <Action libelle={t.toutLu} apparence="discret" action={toutMarquerLu} />
);

/** Toute la ligne mène à la page ; l'ouvrir marque la notification comme lue. */
function Ligne({ notification }: { notification: Notification }) {
  const role = useSession().data?.role ?? 'CLIENT';
  const { phrase, detail } = phraseNotification(notification, role);
  const lire = useLecture(notification);
  return (
    <Link to={lienDe(notification, role)} onClick={lire} className={classeDe(notification)}>
      <Visage notification={notification} />
      <span className="notification-texte">
        <strong>{phrase}</strong>
        {detail && <span className="discret">{detail}</span>}
      </span>
      <time dateTime={notification.creeLe}>{formaterHeure(notification.creeLe)}</time>
      {!notification.lue && <span className="point-non-lu" title={t.nonLue} />}
      {!notification.lue && <span className="visuellement-cache">{t.nonLue}</span>}
    </Link>
  );
}

const classeDe = ({ lue }: Notification) => (lue ? 'notification' : 'notification non-lue');

function useLecture({ id, lue }: Notification) {
  const requetes = useQueryClient();
  return () => {
    if (lue) return;
    void marquerLue(id).then(() =>
      requetes.invalidateQueries({ queryKey: ['notifications-non-lues'] }),
    );
  };
}

const ICONES: Record<Notification['type'], NomIcone> = {
  NOUVELLE_DEMANDE: 'demandes',
  NOUVELLE_OFFRE: 'offres',
  NOUVEAU_MESSAGE: 'message',
  OFFRE_ACCEPTEE: 'coche',
  MISSION_PLANIFIEE: 'calendrier',
  MISSION_DEMARREE: 'outil',
  MISSION_TERMINEE: 'etoile',
  MISSION_ANNULEE: 'fermer',
  NOUVEL_AVIS: 'etoile',
};

/** Le visage de l'artisan quand on connaît son nom, sinon une icône du type d'événement. */
function Visage({ notification: { nom, type } }: { notification: Notification }) {
  if (nom && (type === 'NOUVELLE_OFFRE' || type === 'NOUVEAU_MESSAGE')) return <Avatar nom={nom} />;
  return (
    <span className="notification-icone">
      <Icone nom={ICONES[type]} />
    </span>
  );
}
