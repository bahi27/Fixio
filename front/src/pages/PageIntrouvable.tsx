import { Link } from 'react-router-dom';
import { Page } from '../composants/Page';
import { textes } from '../textes';

export function PageIntrouvable() {
  return (
    <Page titre={textes.commun.introuvableTitre}>
      <p>{textes.commun.introuvable}</p>
      <Link to="/">{textes.commun.retourAccueil}</Link>
    </Page>
  );
}
