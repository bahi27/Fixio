import { Link } from 'react-router-dom';
import { useSession } from '../auth/session';
import { Page } from '../composants/Page';
import { TuilesMetiers } from '../composants/TuilesMetiers';
import { useTitrePage } from '../composants/useTitrePage';
import { textes } from '../textes';
import { AccueilAdmin } from './AccueilAdmin';
import { BandeauArtisan, Confiance, Etapes } from './AccueilSections';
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
    <div className="accueil">
      <HautDePage />
      <TuilesMetiers />
      {connecte ? <DernieresClient /> : <Explications />}
    </div>
  );
}

function HautDePage() {
  const titre = useTitrePage(t.titre);
  return (
    <section className="accueil-haut" aria-labelledby="titre-accueil">
      <div>
        <h1 id="titre-accueil" ref={titre} tabIndex={-1}>
          {t.titre}
        </h1>
        <p className="accueil-accroche">{t.accroche}</p>
        <Link to="/demandes/nouvelle" className="bouton bouton-principal">
          {t.deposer}
        </Link>
        <p className="accueil-gratuit">{t.gratuit}</p>
      </div>
      <img src="/illustrations/accueil-maison.svg" alt={t.illustration} width={600} height={480} />
    </section>
  );
}

const Explications = () => (
  <>
    <Etapes />
    <Confiance />
    <BandeauArtisan />
  </>
);
