import { Link } from 'react-router-dom';
import { useSession } from '../auth/session';
import { Page } from '../composants/Page';
import { TuilesMetiers } from '../composants/TuilesMetiers';
import { textes } from '../textes';
import { AccueilAdmin } from './AccueilAdmin';
import { BandeauArtisan, Confiance, Etapes, Exemples } from './AccueilSections';
import { DernieresArtisan, DernieresClient } from './DernieresDemandes';

const { accueil: t } = textes;

/** L'artisan et l'administration arrivent sur leur travail ; les autres, sur la présentation. */
export function Accueil() {
  const role = useSession().data?.role;
  if (role === 'ARTISAN') {
    return (
      <Page titre={t.titreArtisan}>
        <DernieresArtisan />
      </Page>
    );
  }
  if (role === 'ADMIN') {
    return (
      <Page titre={t.titreAdmin}>
        <AccueilAdmin />
      </Page>
    );
  }
  return <Presentation connecte={role === 'CLIENT'} />;
}

/** Un client déjà inscrit connaît le service : il retrouve ses demandes à la place des explications. */
function Presentation({ connecte }: { connecte: boolean }) {
  return (
    <Page titre={t.titre} classe="accueil">
      <p className="accueil-accroche">{t.accroche}</p>
      <Link to="/demandes/nouvelle" className="bouton bouton-principal">
        {t.deposer}
      </Link>
      <p className="accueil-gratuit">{t.gratuit}</p>
      <TuilesMetiers />
      {connecte ? <DernieresClient /> : <Explications />}
    </Page>
  );
}

const Explications = () => (
  <>
    <Etapes />
    <Confiance />
    <Exemples />
    <BandeauArtisan />
  </>
);
