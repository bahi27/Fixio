import { Navigate, Outlet, useLocation } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { Donnees } from '../composants/Donnees';
import { PageIntrouvable } from '../pages/PageIntrouvable';
import { useSession } from './session';

/**
 * Réserve des pages à un rôle. Ce n'est qu'un confort d'affichage : le serveur refuse de toute façon
 * chaque appel non autorisé.
 */
export function Garde({ role }: { role: Role }) {
  const session = useSession();
  const { pathname, search } = useLocation();
  return (
    <Donnees requete={session}>
      {(utilisateur) => {
        if (!utilisateur) {
          return <Navigate to="/connexion" replace state={{ retour: pathname + search }} />;
        }
        // La clé remonte les pages à neuf si un autre compte s'est connecté entre-temps.
        return utilisateur.role === role ? <Outlet key={utilisateur.id} /> : <PageIntrouvable />;
      }}
    </Donnees>
  );
}
