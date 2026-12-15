import { textes } from '../textes';

type Valeur = keyof typeof textes.statuts;
type Ton = 'actif' | 'positif' | 'attente' | 'negatif' | 'neutre';

const TONS: Partial<Record<Valeur, Ton>> = {
  PUBLIEE: 'actif',
  PLANIFIEE: 'actif',
  EN_COURS: 'actif',
  ATTRIBUEE: 'positif',
  ACCEPTEE: 'positif',
  TERMINEE: 'positif',
  VERIFIE: 'positif',
  EN_ATTENTE: 'attente',
  PAYE: 'positif',
  LIBERE: 'positif',
  REMBOURSE: 'neutre',
  ACTIF: 'positif',
  EFFECTUE: 'positif',
  EN_ATTENTE_COMPTE: 'attente',
  RESTREINT: 'attente',
  A_RELANCER: 'negatif',
  REFUSEE: 'negatif',
  REFUSE: 'negatif',
};

/** Pastille de statut : le mot dit l'état, la couleur ne fait que l'appuyer. */
export function Statut({ valeur }: { valeur: Valeur }) {
  return (
    <span className={`statut statut-${TONS[valeur] ?? 'neutre'}`}>{textes.statuts[valeur]}</span>
  );
}
