import { Navigate, Outlet, useLocation } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { Donnees } from '../composants/Donnees';
import { PageIntrouvable } from '../pages/PageIntrouvable';
import { textes } from '../textes';
import { Page } from '../composants/Page';
import { useSession } from './session';

/**
 * Réserve des pages à un ou plusieurs rôles. Ce n'est qu'un confort d'affichage : le serveur refuse de toute façon
 * chaque appel non autorisé.
 */
export function Garde({ role }: { role: Role | readonly Role[] }) {
  const roles: readonly Role[] = typeof role === 'string' ? [role] : role;
  const session = useSession();
  const { pathname, search } = useLocation();
  if (session.isError) return <SessionIllisible requete={session} />;
  return (
    <Donnees requete={session}>
      {(utilisateur) => {
        if (!utilisateur) {
          return <Navigate to="/connexion" replace state={{ retour: pathname + search }} />;
        }
        // La clé remonte les pages à neuf si un autre compte s'est connecté entre-temps.
        return roles.includes(utilisateur.role) ? (
          <Outlet key={utilisateur.id} />
        ) : (
          <PageIntrouvable />
        );
      }}
    </Donnees>
  );
}

/** Le serveur ne répond pas : la page garde un titre, l'explication et le bouton « Réessayer ». */
function SessionIllisible({ requete }: { requete: ReturnType<typeof useSession> }) {
  return (
    <Page titre={textes.commun.erreurTitre}>
      <Donnees requete={requete}>{() => null}</Donnees>
    </Page>
  );
}
