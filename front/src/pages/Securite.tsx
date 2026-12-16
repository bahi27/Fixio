import { Link } from 'react-router-dom';
import { Icone } from '../composants/Icone';
import { Page } from '../composants/Page';
import { textes } from '../textes';

const { titre, rubriques } = textes.securite;
type Rubrique = (typeof rubriques)[number];

export function Securite() {
  return (
    <Page titre={titre} classe="page-securite">
      {rubriques.map((rubrique) => (
        <Bloc key={rubrique.titre} rubrique={rubrique} />
      ))}
    </Page>
  );
}

function Bloc({ rubrique }: { rubrique: Rubrique }) {
  return (
    <section className="carte">
      <h2 className="avec-icone">
        <Icone nom={rubrique.icone} />
        {rubrique.titre}
      </h2>
      {rubrique.phrases.map((phrase) => (
        <p key={phrase}>{phrase}</p>
      ))}
      {'lien' in rubrique && <Link to={rubrique.lien.vers}>{rubrique.lien.texte}</Link>}
    </section>
  );
}
