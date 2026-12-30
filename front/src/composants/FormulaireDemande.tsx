import { useState } from 'react';
import { z } from 'zod';
import { schemaUrgence } from '../api/schemas';
import type { Adresse } from '../api/schemas';
import { choix, eurosFacultatif, jourFutur, photos, precisionMetier, texte } from '../regles';
import { textes } from '../textes';
import { ChampsProbleme, ChampsQuandEtOu, MetierDuBesoin, NOUVELLE } from './ChampsDemande';
import { FormulaireEnEtapes } from './FormulaireEnEtapes';
import { useFormulaire } from './useFormulaire';

const { nouvelleDemande: t } = textes;
const PHOTOS_MAX = 5;

/** Les trois étapes : le métier ; le problème et ses photos ; la date, l'adresse et le budget. */
const metier = z.object({ specialiteId: choix, precisionMetier });
const probleme = z.object({
  titre: texte(120),
  description: texte(5000),
  photos: photos.refine((choisies) => choisies.length <= PHOTOS_MAX, { error: t.tropDePhotos }),
});
const quand = z.object({
  budgetCentimes: eurosFacultatif,
  dateInterventionSouhaitee: jourFutur('12:00'),
  urgence: schemaUrgence,
});
const adresseConnue = quand.extend({ adresseId: choix });
const nouvelleAdresse = quand.extend({ rue: texte(200), codePostal: texte(20), ville: texte(100) });

const besoin = metier.extend(probleme.shape);
const avecAdresseConnue = besoin.extend(adresseConnue.shape);
const avecNouvelleAdresse = besoin.extend(nouvelleAdresse.shape);

export type SaisieDemande =
  z.output<typeof avecAdresseConnue> | z.output<typeof avecNouvelleAdresse>;

interface Proprietes {
  adresses: Adresse[];
  envoyer: (saisie: SaisieDemande) => Promise<void>;
  envoi: string;
  suite?: string;
}

export function FormulaireDemande({ adresses, envoyer, envoi, suite }: Proprietes) {
  const parDefaut = adresses.find((adresse) => adresse.parDefaut) ?? adresses[0];
  const [choisie, setChoisie] = useState(String(parDefaut?.id ?? NOUVELLE));
  const schema = choisie === NOUVELLE ? avecNouvelleAdresse : avecAdresseConnue;
  const etat = useFormulaire<typeof avecAdresseConnue | typeof avecNouvelleAdresse>(
    schema,
    envoyer,
  );
  const etapes = etapesDemande({ adresses, choisie, surChoix: setChoisie }, suite);
  return <FormulaireEnEtapes etat={etat} etapes={etapes} envoi={envoi} />;
}

const etapesDemande = (adresse: Parameters<typeof ChampsQuandEtOu>[0], suite?: string) => [
  { titre: t.etapeMetier, schema: metier, contenu: <MetierDuBesoin />, suite: t.suiteMetier },
  { titre: t.etapeProbleme, schema: probleme, contenu: <ChampsProbleme />, suite: t.suiteProbleme },
  {
    titre: t.etapeQuandOu,
    schema: adresse.choisie === NOUVELLE ? nouvelleAdresse : adresseConnue,
    contenu: <ChampsQuandEtOu {...adresse} />,
    suite,
  },
];
