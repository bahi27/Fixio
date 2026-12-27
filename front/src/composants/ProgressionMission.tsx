import { textes } from '../textes';

const { missions: t } = textes;

/** Barre d'avancement en étapes nommées ; absente pour une mission annulée. */
export function ProgressionMission({
  etapes,
  faites,
}: {
  etapes: readonly string[];
  faites: number;
}) {
  if (faites === 0) return null;
  return (
    <ol className="progression" aria-label={t.avancement}>
      {etapes.map((etape, rang) => (
        <Etape key={etape} nom={etape} faite={rang < faites} courante={rang === faites - 1} />
      ))}
    </ol>
  );
}

const Etape = ({ nom, faite, courante }: { nom: string; faite: boolean; courante: boolean }) => (
  <li
    className={faite ? 'progression-faite' : undefined}
    aria-current={courante ? 'step' : undefined}
  >
    {nom}
    {faite && <span className="visuellement-cache"> ({t.fait})</span>}
  </li>
);
