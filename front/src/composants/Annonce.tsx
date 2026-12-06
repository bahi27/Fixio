import { useState } from 'react';
import type { ReactNode, RefObject } from 'react';
import { Link } from 'react-router-dom';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';

interface Proprietes {
  titre: string;
  /** Sans lien, la carte n'ouvre rien (élément clos). */
  lien?: string;
  niveau?: 2 | 3;
  vignette: ReactNode;
  pastille?: ReactNode;
  prix?: ReactNode;
  infos?: [NomIcone, string][];
  children?: ReactNode;
}

/** Carte d'une liste : vignette, titre sur deux lignes au plus, prix, informations, statut. */
export function Annonce(proprietes: Proprietes) {
  const { vignette, pastille, prix, infos = [], children } = proprietes;
  return (
    <article className="annonce">
      {vignette}
      {pastille}
      <Titre {...proprietes} />
      {prix && <p className="annonce-prix">{prix}</p>}
      <Infos infos={infos} />
      {children}
    </article>
  );
}

function Titre({ titre, lien, niveau = 2 }: Proprietes) {
  const Balise = niveau === 2 ? 'h2' : 'h3';
  return <Balise className="annonce-titre">{lien ? <Link to={lien}>{titre}</Link> : titre}</Balise>;
}

function Infos({ infos }: { infos: [NomIcone, string][] }) {
  return (
    <p className="annonce-meta">
      {infos.map(([icone, texte]) => (
        <span key={texte} className="avec-icone">
          <Icone nom={icone} />
          {texte}
        </span>
      ))}
    </p>
  );
}

interface Image {
  icone: NomIcone;
  /** Adresse de la photo, quand il y en a une. */
  photo?: string;
  cible?: RefObject<HTMLDivElement>;
}

/** Photo de l'élément, ou à défaut l'icône de son métier. Décorative : le titre suit. */
export function Vignette({ icone, photo, cible }: Image) {
  const [illisible, setIllisible] = useState(false);
  return (
    <div ref={cible} className="vignette">
      {photo && !illisible ? (
        <img src={photo} alt="" loading="lazy" onError={() => setIllisible(true)} />
      ) : (
        <Icone nom={icone} />
      )}
    </div>
  );
}

/** Pastille sans statut d'API, par exemple l'urgence. */
export function Pastille({ ton, children }: { ton: 'attente' | 'neutre'; children: ReactNode }) {
  return <span className={`statut statut-${ton}`}>{children}</span>;
}
