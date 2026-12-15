import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireNotifications, marquerLue, toutMarquerLu } from '../api/echanges';
import type { Notification, Role } from '../api/schemas';
import { useSession } from '../auth/session';
import { Action } from '../composants/Action';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { formaterDateHeure } from '../format';
import { textes } from '../textes';
import { LienVers } from '../composants/SuiteListeVide';

const { notifications: t } = textes;

/** Page où mène une notification ; chaque participant a ses propres routes. */
export function lienDe({ type, cibleId }: Notification, role: Role): string {
  if (type === 'NOUVELLE_OFFRE') return `/demandes/${cibleId}#offres`;
  if (type === 'NOUVEL_AVIS') return '/artisan/profil';
  const mission = role === 'ARTISAN' ? `/artisan/missions/${cibleId}` : `/missions/${cibleId}`;
  return type === 'NOUVEAU_MESSAGE' ? `${mission}#messages` : mission;
}

export function Notifications() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['notifications', page],
    queryFn: () => lireNotifications(page),
  });
  return (
    <Page titre={t.titre} classe="page-etroite">
      {requete.data && requete.data.total > 0 && <ToutMarquerLu />}
      <Liste
        requete={requete}
        vide={t.vide}
        siVide={<LienVers chemin="/" texte={textes.commun.retourAccueil} />}
      >
        {(notification) => <Ligne notification={notification} />}
      </Liste>
    </Page>
  );
}

function ToutMarquerLu() {
  return (
    <div className="actions-tete">
      <Action libelle={t.toutLu} apparence="secondaire" action={toutMarquerLu} />
    </div>
  );
}

function Ligne({ notification }: { notification: Notification }) {
  const role = useSession().data?.role ?? 'CLIENT';
  const phrase = t.phrases[notification.type](notification.cibleId);
  return (
    <article className={notification.lue ? 'notification' : 'notification non-lue'}>
      {!notification.lue && <span className="pastille-texte">{t.nonLue}</span>}
      <p>
        <Link to={lienDe(notification, role)}>{phrase}</Link>
      </p>
      <p className="discret">{formaterDateHeure(notification.creeLe)}</p>
      {!notification.lue && <MarquerLue id={notification.id} phrase={phrase} />}
    </article>
  );
}

function MarquerLue({ id, phrase }: { id: number; phrase: string }) {
  return (
    <Action
      libelle={t.marquerLue}
      nomComplet={t.marquerLueNom(phrase)}
      apparence="discret"
      action={() => marquerLue(id)}
    />
  );
}
