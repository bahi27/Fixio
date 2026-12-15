import { Link } from 'react-router-dom';

/** Action principale qui mène à une autre page. */
export function LienPrincipal({ vers, texte }: { vers: string; texte: string }) {
  return (
    <Link to={vers} className="bouton bouton-principal">
      {texte}
    </Link>
  );
}
