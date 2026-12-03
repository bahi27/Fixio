import { textes } from '../textes';

type Valeur = keyof typeof textes.statuts;

const TONS: Partial<Record<Valeur, string>> = {
  PUBLIEE: 'actif',
  EN_COURS: 'actif',
  PLANIFIEE: 'actif',
  ATTRIBUEE: 'positif',
  ACCEPTEE: 'positif',
  TERMINEE: 'positif',
  VERIFIE: 'positif',
};

/** Le statut est écrit en toutes lettres : la couleur ne fait que l'appuyer. */
export function Statut({ valeur }: { valeur: Valeur }) {
  return (
    <span className={`statut statut-${TONS[valeur] ?? 'neutre'}`}>{textes.statuts[valeur]}</span>
  );
}
