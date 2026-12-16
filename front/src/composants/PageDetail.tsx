import type { ComponentProps, FocusEvent, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { textes } from '../textes';
import { Icone } from './Icone';
import { SectionsDetail } from './SectionsDetail';
import type { SectionDetail } from './SectionsDetail';
import { Statut } from './Statut';
import { useTitrePage } from './useTitrePage';

const { detail: t } = textes;

interface Lien {
  chemin: string;
  titre: string;
}

interface Cadre {
  /** Précis : « Mission : fuite sous l'évier », jamais « Détail ». */
  titre: string;
  /** Pages au-dessus de celle-ci ; la dernière est la liste où revenir. */
  parents: readonly [Lien, ...Lien[]];
  statut?: ComponentProps<typeof Statut>['valeur'];
  children: ReactNode;
}

/** Gabarit de toutes les pages de détail : fil d'Ariane, titre, statut, puis le corps. */
export function PageDetail({ titre, parents, statut, children }: Cadre) {
  const enTete = useTitrePage(titre);
  const liste = parents[parents.length - 1] ?? parents[0];
  return (
    <div className="page-detail">
      <FilAriane parents={parents} titre={titre} />
      <div className="detail-titre">
        <h1 ref={enTete} tabIndex={-1}>
          {titre}
        </h1>
        {statut && <Statut valeur={statut} />}
      </div>
      {children}
      <Link to={liste.chemin} className="retour-liste">
        {t.retourListe}
      </Link>
    </div>
  );
}

function FilAriane({ parents, titre }: Pick<Cadre, 'parents' | 'titre'>) {
  return (
    <nav aria-label={t.filAriane} className="fil-ariane">
      <ol>
        {[{ chemin: '/', titre: textes.navigation.accueil }, ...parents].map((parent) => (
          <li key={parent.chemin}>
            <Link to={parent.chemin}>{parent.titre}</Link>
          </li>
        ))}
        <li aria-current="page">{titre}</li>
      </ol>
    </nav>
  );
}

interface Corps {
  /** Trois au maximum : prix, date, interlocuteur. */
  reperes: [string, ReactNode][];
  /** Une phrase : ce que la personne doit faire ou attendre. */
  etape: string;
  /** La seule action principale de la page. */
  action: ReactNode;
  autresActions?: ReactNode;
  /** Cinq au maximum, de la plus utile à la moins utile. */
  sections: SectionDetail[];
  /** Annuler, retirer, suspendre : en bas, avec confirmation. */
  zoneSensible?: ReactNode;
}

/** Contenu d'une page de détail, une fois l'élément lu. */
export function CorpsDetail(corps: Corps) {
  return (
    <>
      <Reperes reperes={corps.reperes} />
      <section className="prochaine-etape" aria-labelledby="titre-etape">
        <Icone nom="drapeau" />
        <div>
          <h2 id="titre-etape">{t.prochaineEtape}</h2>
          <p>{corps.etape}</p>
        </div>
        <div className="actions">
          {corps.action}
          {corps.autresActions && <AutresActions>{corps.autresActions}</AutresActions>}
        </div>
      </section>
      <SectionsDetail sections={corps.sections} />
      {corps.zoneSensible && <ZoneSensible>{corps.zoneSensible}</ZoneSensible>}
    </>
  );
}

function Reperes({ reperes }: Pick<Corps, 'reperes'>) {
  return (
    <dl className="reperes">
      {reperes.map(([intitule, valeur]) => (
        <div key={intitule}>
          <dt>{intitule}</dt>
          <dd>{valeur}</dd>
        </div>
      ))}
    </dl>
  );
}

/** Le menu se referme dès que la personne passe à autre chose, sauf dans une fenêtre qu'il ouvre. */
function refermer({ currentTarget, relatedTarget }: FocusEvent<HTMLDetailsElement>) {
  if (relatedTarget && !currentTarget.contains(relatedTarget)) currentTarget.open = false;
}

function AutresActions({ children }: { children: ReactNode }) {
  return (
    <details className="autres-actions" onBlur={refermer}>
      <summary className="bouton bouton-secondaire">{t.autresActions}</summary>
      <div className="autres-actions-liste">{children}</div>
    </details>
  );
}

function ZoneSensible({ children }: { children: ReactNode }) {
  return (
    <section className="zone-danger" aria-labelledby="titre-zone-sensible">
      <h2 id="titre-zone-sensible">{t.zoneSensible}</h2>
      <p>{t.zoneSensibleAide}</p>
      {children}
    </section>
  );
}
