import { useQuery, useQueryClient } from '@tanstack/react-query';
import { connecter, deconnecter, lireSession } from '../api/compte';
import { CLE_SESSION } from '../api/requetes';
import type { Role, Utilisateur } from '../api/schemas';

/** La session vit dans le cookie : on demande au serveur qui est connecté. */
export function useSession() {
  return useQuery({ queryKey: CLE_SESSION, queryFn: lireSession, staleTime: 60_000 });
}

/** Première page utile de chaque rôle. */
export const ACCUEILS: Record<Role, string> = {
  CLIENT: '/demandes',
  ARTISAN: '/artisan/demandes',
  ADMIN: '/admin/artisans',
};

export function useActionsSession() {
  const requetes = useQueryClient();
  const remplacer = (utilisateur: Utilisateur | null) => {
    requetes.removeQueries({ predicate: (requete) => requete.queryKey[0] !== 'session' });
    requetes.setQueryData(CLE_SESSION, utilisateur);
  };
  return {
    ouvrir: async (email: string, motDePasse: string) => {
      const utilisateur = await connecter(email, motDePasse);
      remplacer(utilisateur);
      return utilisateur;
    },
    /** Session déjà fermée par le serveur (compte supprimé) : on oublie tout côté navigateur. */
    oublier: () => remplacer(null),
    /** `quitter` éloigne de la page privée avant d'effacer les données. */
    fermer: async (quitter: () => Promise<void> | void) => {
      await deconnecter();
      await quitter();
      remplacer(null);
    },
  };
}
