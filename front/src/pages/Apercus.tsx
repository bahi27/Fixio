import { textes } from '../textes';

const { apercus } = textes.accueil;

/**
 * Petits dessins de « Comment ça marche ». Purement décoratifs : le texte de l'étape suffit. Les visages
 * dessinés ne servent qu'ici, jamais pour une vraie personne.
 */
export function Apercu({ rang }: { rang: number }) {
  return (
    <div className="apercu" aria-hidden="true">
      {[<Demande key="d" />, <Offres key="o" />, <Passage key="p" />][rang]}
    </div>
  );
}

const Visage = ({ dessin, taille }: { dessin: string; taille: number }) => (
  <img src={`/illustrations/${dessin}`} alt="" width={taille} height={taille} />
);

const Demande = () => (
  <div className="apercu-carte apercu-demande">
    <img src="/illustrations/photo-fuite.svg" alt="" width={84} height={48} />
    <span>{apercus.citation}</span>
  </div>
);

const Offres = () => (
  <div className="apercu-carte apercu-offres">
    {apercus.prix.map((prix, rang) => (
      <p key={prix}>
        <Visage dessin={rang === 0 ? 'visage-a.svg' : 'visage-b.svg'} taille={30} />
        <strong>{prix}</strong>
      </p>
    ))}
  </div>
);

const Passage = () => (
  <div className="apercu-carte apercu-passage">
    <Visage dessin="visage-b.svg" taille={44} />
    <span>
      <strong>{apercus.passage}</strong>
      {apercus.heure}
    </span>
  </div>
);
