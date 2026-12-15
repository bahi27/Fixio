import type { Demande, DemandeArtisan } from '../api/schemas';
import { formaterDate } from '../format';
import { textes } from '../textes';
import { Details } from './Details';
import { nomMetier, useMetiers } from './metiers';

const { demandes: t } = textes;

/** Ce que le client demande, sans le budget : l'artisan voit la même section. */
export function Besoin({ demande }: { demande: Demande | DemandeArtisan }) {
  const metiers = useMetiers();
  return (
    <>
      <p className="texte-libre">{demande.description}</p>
      <Details
        lignes={[
          [t.metier, nomMetier(metiers.data, demande.specialiteId)],
          [t.urgence, textes.urgences[demande.urgence]],
          [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
          [t.lieu, `${demande.codePostal} ${demande.ville}`],
        ]}
      />
    </>
  );
}
