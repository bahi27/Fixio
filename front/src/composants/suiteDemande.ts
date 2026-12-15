import type { Demande } from '../api/schemas';
import { textes } from '../textes';

const { demande: t } = textes.suite;

export type ActionDemande = 'PUBLIER' | 'VOIR_OFFRES' | 'VOIR_MISSIONS' | 'NOUVELLE_DEMANDE';

/** La phrase « Prochaine étape » du client et l'action principale qui va avec. */
export function suiteDemande(
  { statut, masquee }: Demande,
  offreEnAttente: boolean,
): [etape: string, action: ActionDemande] {
  if (masquee) return [t.masquee, 'NOUVELLE_DEMANDE'];
  switch (statut) {
    case 'BROUILLON':
      return [t.brouillon, 'PUBLIER'];
    case 'PUBLIEE':
      return [offreEnAttente ? t.choisir : t.attente, 'VOIR_OFFRES'];
    case 'ATTRIBUEE':
      return [t.attribuee, 'VOIR_MISSIONS'];
    case 'TERMINEE':
      return [t.terminee, 'NOUVELLE_DEMANDE'];
    case 'ANNULEE':
      return [t.annulee, 'NOUVELLE_DEMANDE'];
  }
}
