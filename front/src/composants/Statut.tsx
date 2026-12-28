import { textes } from '../textes';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';

type Valeur = keyof typeof textes.statuts;
export type Ton = 'actif' | 'positif' | 'attente' | 'negatif' | 'neutre';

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

const ICONES: Record<Ton, NomIcone> = {
  actif: 'fleche',
  positif: 'coche',
  attente: 'horloge',
  negatif: 'fermer',
  neutre: 'information',
};

/** Pastille de statut : l'icône et le mot disent l'état, la couleur ne fait que l'appuyer. */
export function Statut({ valeur }: { valeur: Valeur }) {
  return <PastilleTon ton={TONS[valeur] ?? 'neutre'} texte={textes.statuts[valeur]} />;
}

/** Même pastille, pour un état composé par l'écran (« 3 réponses », « Rendez-vous pris »). */
export function PastilleTon({ ton, texte }: { ton: Ton; texte: string }) {
  return (
    <span className={`statut statut-${ton}`}>
      <Icone nom={ICONES[ton]} />
      {texte}
    </span>
  );
}
