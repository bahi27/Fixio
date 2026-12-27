import { useQueryClient } from '@tanstack/react-query';
import { z } from 'zod';
import { modifierIdentite } from '../api/compte';
import { CLE_SESSION } from '../api/requetes';
import type { Utilisateur } from '../api/schemas';
import { texte } from '../regles';
import { textes } from '../textes';
import { Champ } from './Champ';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { artisan: t, inscription } = textes;
const schema = z.object({ telephone: texte(20) });

/** Un artisan inscrit avant que le numéro soit demandé l'ajoute avant sa prochaine offre. */
export function AjoutTelephone({ utilisateur }: { utilisateur: Utilisateur }) {
  const requetes = useQueryClient();
  const etat = useFormulaire(schema, async ({ telephone }) => {
    const { email, nom, prenom } = utilisateur;
    requetes.setQueryData(CLE_SESSION, await modifierIdentite({ email, nom, prenom, telephone }));
  });
  return (
    <div className="ajout-telephone">
      <p>{t.telephoneAvantOffre}</p>
      <Formulaire etat={etat} envoi={t.enregistrerTelephone}>
        <Champ nom="telephone" type="tel" etiquette={inscription.telephone} autoComplete="tel" />
      </Formulaire>
    </div>
  );
}
