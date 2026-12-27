import type { Demande, DemandeArtisan } from '../api/schemas';
import type { Metiers } from '../api/metiers';
import { formaterDate, formaterFourchette } from '../format';
import { textes } from '../textes';
import { nomMetier } from './metiers';

const { demandes: t } = textes;

/** Type, ville et date, sous le titre. */
export const sousTitreDemande = (demande: Demande | DemandeArtisan, metiers?: Metiers) => [
  nomMetier(metiers, demande.specialiteId, demande.precisionMetier),
  demande.ville,
  formaterDate(demande.dateInterventionSouhaitee),
];

/** Le budget n'est donné que par la demande du client : l'artisan ne le voit pas. */
export function resumeDemande(
  demande: Demande | DemandeArtisan,
  metiers?: Metiers,
): [string, string][] {
  const budget: [string, string][] =
    'budgetMinCentimes' in demande
      ? [[t.budget, formaterFourchette(demande.budgetMinCentimes, demande.budgetMaxCentimes)]]
      : [];
  return [
    [t.metier, nomMetier(metiers, demande.specialiteId, demande.precisionMetier)],
    ...budget,
    [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
    [t.lieu, `${demande.codePostal} ${demande.ville}`],
    [t.urgence, textes.urgences[demande.urgence]],
  ];
}
