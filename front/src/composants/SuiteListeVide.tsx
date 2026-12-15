import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { textes } from '../textes';

/** Bouton d'une liste vide : où aller pour qu'elle se remplisse. */
export function LienVers({ chemin, texte }: { chemin: string; texte: string }) {
  return (
    <Link to={chemin} className="bouton bouton-secondaire">
      {texte}
    </Link>
  );
}

/** Liste vide de l'administration : retirer les filtres s'il y en a, sinon revenir à l'accueil. */
export function SuiteAdmin() {
  const { pathname } = useLocation();
  const filtree = [...useSearchParams()[0].keys()].length > 0;
  return filtree ? (
    <LienVers chemin={pathname} texte={textes.admin.effacerFiltres} />
  ) : (
    <LienVers chemin="/" texte={textes.commun.retourAccueil} />
  );
}
