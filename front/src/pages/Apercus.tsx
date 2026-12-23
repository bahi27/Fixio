import { Icone } from '../composants/Icone';
import { textes } from '../textes';

const { apercus } = textes.accueil;

/** Petits écrans de l'application, dessinés en HTML. Purement décoratifs : le texte de l'étape suffit. */
export function Apercu({ rang }: { rang: number }) {
  return (
    <div className="apercu" aria-hidden="true">
      <div className="apercu-ecran">
        {[<Demande key="d" />, <Offres key="o" />, <Suivi key="s" />][rang]}
      </div>
    </div>
  );
}

const Demande = () => (
  <>
    <p className="apercu-question">{apercus.demande.question}</p>
    <p className="apercu-champ">{apercus.demande.reponse}</p>
    <div className="apercu-photos">
      <span className="apercu-photo">
        <Icone nom="cadenas" />
      </span>
      <span className="apercu-photo apercu-ajout">{apercus.demande.photo}</span>
    </div>
  </>
);

const Offres = () => (
  <ul className="apercu-offres">
    {apercus.offres.map(([quand, prix], rang) => (
      <li key={quand} className={rang === 0 ? 'apercu-choisie' : undefined}>
        <span>{quand}</span>
        <strong>{prix}</strong>
      </li>
    ))}
  </ul>
);

const Suivi = () => (
  <ul className="apercu-suivi">
    {apercus.suivi.map(([etape, faite]) => (
      <li key={etape} className={faite ? 'apercu-faite' : undefined}>
        <span className="apercu-puce">{faite && <Icone nom="coche" />}</span>
        {etape}
      </li>
    ))}
  </ul>
);
