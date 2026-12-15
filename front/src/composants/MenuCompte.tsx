import { useMutation } from '@tanstack/react-query';
import { NavLink, useNavigate } from 'react-router-dom';
import type { Utilisateur } from '../api/schemas';
import { useActionsSession } from '../auth/session';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { Icone } from './Icone';

const { navigation } = textes;

/** Nom de la personne connectée et déconnexion. */
export function MenuCompte({ utilisateur }: { utilisateur: Utilisateur }) {
  const { fermer } = useActionsSession();
  const naviguer = useNavigate();
  const sortie = useMutation({
    mutationFn: () => fermer(() => naviguer('/', { flushSync: true })),
  });
  return (
    <div className="compte">
      <NomCompte utilisateur={utilisateur} />
      <Bouton apparence="discret" enCours={sortie.isPending} onClick={() => sortie.mutate()}>
        <Icone nom="sortie" />
        {navigation.deconnexion}
      </Bouton>
      {sortie.isError && <span role="alert">{textes.erreurs.reseau}</span>}
    </div>
  );
}

/** Client et artisan gèrent leur compte (données, suppression) depuis leur nom. */
function NomCompte({ utilisateur }: { utilisateur: Utilisateur }) {
  const contenu = (
    <>
      <Icone nom="utilisateur" />
      {navigation.connecteEnTantQue(utilisateur.prenom)}
    </>
  );
  if (utilisateur.role === 'ADMIN') return <span className="compte-nom">{contenu}</span>;
  return (
    <NavLink to="/compte" className="compte-nom lien-menu" title={navigation.monCompte}>
      {contenu}
    </NavLink>
  );
}
