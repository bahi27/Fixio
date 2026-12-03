import { useMutation } from '@tanstack/react-query';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import type { Role, Utilisateur } from '../api/schemas';
import { useActionsSession, useSession } from '../auth/session';
import { textes } from '../textes';
import { Bouton } from './Bouton';

const { navigation } = textes;

const LIENS: Record<Role, [string, string][]> = {
  CLIENT: [
    ['/demandes', navigation.mesDemandes],
    ['/missions', navigation.mesMissions],
  ],
  ARTISAN: [
    ['/artisan/demandes', navigation.demandesDisponibles],
    ['/artisan/offres', navigation.mesOffres],
    ['/artisan/missions', navigation.mesMissions],
    ['/artisan/profil', navigation.monProfil],
  ],
  ADMIN: [['/admin/artisans', navigation.verification]],
};

const LIENS_VISITEUR: [string, string][] = [
  ['/connexion', navigation.connexion],
  ['/inscription', navigation.inscription],
];

export function EnTete() {
  const { data: utilisateur } = useSession();
  return (
    <header className="en-tete">
      <div className="largeur">
        <Link to="/" className="marque">
          {textes.commun.marque}
        </Link>
        <Menu liens={utilisateur ? LIENS[utilisateur.role] : LIENS_VISITEUR} />
        {utilisateur && <Deconnexion utilisateur={utilisateur} />}
      </div>
    </header>
  );
}

function Menu({ liens }: { liens: [string, string][] }) {
  return (
    <nav aria-label={navigation.principale}>
      <ul>
        {liens.map(([chemin, libelle]) => (
          <li key={chemin}>
            <NavLink to={chemin}>{libelle}</NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}

function Deconnexion({ utilisateur }: { utilisateur: Utilisateur }) {
  const { fermer } = useActionsSession();
  const naviguer = useNavigate();
  const sortie = useMutation({
    mutationFn: () => fermer(() => naviguer('/', { flushSync: true })),
  });
  return (
    <div className="compte">
      <span className="discret">{navigation.connecteEnTantQue(utilisateur.prenom)}</span>
      <Bouton apparence="secondaire" enCours={sortie.isPending} onClick={() => sortie.mutate()}>
        {navigation.deconnexion}
      </Bouton>
      {sortie.isError && <span role="alert">{textes.erreurs.reseau}</span>}
    </div>
  );
}
