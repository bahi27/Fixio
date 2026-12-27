import { useMutation } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router-dom';
import type { Utilisateur } from '../api/schemas';
import { useActionsSession } from '../auth/session';
import { textes } from '../textes';
import { Avatar } from './Avatar';
import { Icone } from './Icone';
import { MenuDeroulant } from './MenuDeroulant';

const { navigation } = textes;

/** Le visage de la personne connectée ouvre son menu : profil, compte, déconnexion. */
export function MenuCompte({ utilisateur }: { utilisateur: Utilisateur }) {
  const { prenom, nom, photo, role } = utilisateur;
  return (
    <MenuDeroulant
      libelle={navigation.menuCompte(prenom)}
      bouton={<Avatar nom={`${prenom} ${nom}`} photo={photo} taille="petit" />}
    >
      {role === 'ARTISAN' && <Entree vers="/artisan/profil" texte={navigation.monProfil} />}
      {role !== 'ADMIN' && <Entree vers="/compte" texte={navigation.monCompte} />}
      <Deconnexion />
    </MenuDeroulant>
  );
}

const Entree = ({ vers, texte }: { vers: string; texte: string }) => (
  <Link to={vers} role="menuitem">
    {texte}
  </Link>
);

function Deconnexion() {
  const { fermer } = useActionsSession();
  const naviguer = useNavigate();
  const sortie = useMutation({
    mutationFn: () => fermer(() => naviguer('/', { flushSync: true })),
  });
  const quitter = () => !sortie.isPending && sortie.mutate();
  return (
    <>
      <button type="button" role="menuitem" aria-disabled={sortie.isPending} onClick={quitter}>
        <Icone nom="sortie" />
        {navigation.deconnexion}
      </button>
      {sortie.isError && <span role="alert">{textes.erreurs.reseau}</span>}
    </>
  );
}
