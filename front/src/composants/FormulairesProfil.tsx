import { z } from 'zod';
import { modifierProfil } from '../api/artisan';
import type { ProfilArtisan } from '../api/schemas';
import { texte, texteFacultatif } from '../regles';
import { textes } from '../textes';
import { Champ, ChampLong } from './Champ';
import { useFermerLigne } from './fermetureLigne';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { profil: t, monCompte } = textes;

const schemaPresentation = z.object({ description: texteFacultatif(2000) });
const schemaVille = z.object({ villeIntervention: texte(100) });

export function FormulairePresentation({ profil }: { profil: ProfilArtisan }) {
  const fermer = useFermerLigne();
  const etat = useFormulaire(schemaPresentation, async (saisie) => {
    await modifierProfil({ ...profil, ...saisie });
    fermer();
  });
  return (
    <Formulaire etat={etat} envoi={monCompte.valider} apparence="secondaire" toutFacultatif>
      <ChampPresentation defaultValue={profil.description ?? ''} />
    </Formulaire>
  );
}

export function FormulaireVille({ profil }: { profil: ProfilArtisan }) {
  const fermer = useFermerLigne();
  const etat = useFormulaire(schemaVille, async (saisie) => {
    await modifierProfil({ ...profil, ...saisie });
    fermer();
  });
  return (
    <Formulaire etat={etat} envoi={monCompte.valider} apparence="secondaire">
      <ChampVille defaultValue={profil.villeIntervention} />
    </Formulaire>
  );
}

export const ChampVille = ({ defaultValue }: { defaultValue?: string }) => (
  <Champ
    nom="villeIntervention"
    etiquette={t.ville}
    aide={t.villeAide}
    autoComplete="address-level2"
    defaultValue={defaultValue}
  />
);

export const ChampPresentation = ({ defaultValue }: { defaultValue?: string }) => (
  <ChampLong
    nom="description"
    etiquette={t.description}
    aide={t.descriptionAide}
    maxLength={2000}
    defaultValue={defaultValue}
    facultatif
  />
);
