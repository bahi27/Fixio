import { z } from 'zod';
import { creerProfil } from '../api/artisan';
import { nomAffichage, siret, texte, texteFacultatif } from '../regles';
import { textes } from '../textes';
import { Champ, ChampLong } from './Champ';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { profil: t } = textes;

const schemaCreation = z.object({
  nomAffichage: nomAffichage(80),
  numeroSiret: siret,
  villeIntervention: texte(100),
  description: texteFacultatif(2000),
});

/** Premier enregistrement du profil : il part ensuite en vérification. */
export function CreationProfil() {
  const etat = useFormulaire(schemaCreation, creerProfil);
  return (
    <>
      <p className="information">{t.creation}</p>
      <Formulaire etat={etat} envoi={t.envoyer}>
        <ChampsProfil />
      </Formulaire>
    </>
  );
}

function ChampsProfil() {
  return (
    <>
      <Champ
        nom="nomAffichage"
        etiquette={t.nomAffichage}
        aide={t.nomAffichageAide}
        autoComplete="organization"
      />
      <Champ nom="numeroSiret" etiquette={t.siret} aide={t.siretAide} inputMode="numeric" />
      <ChampsPresentation />
    </>
  );
}

function ChampsPresentation() {
  return (
    <>
      <Champ
        nom="villeIntervention"
        etiquette={t.ville}
        aide={t.villeAide}
        autoComplete="address-level2"
      />
      <ChampLong
        nom="description"
        etiquette={t.description}
        aide={t.descriptionAide}
        maxLength={2000}
        facultatif
      />
    </>
  );
}
