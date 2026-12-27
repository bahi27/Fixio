import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { lireAdresses } from '../api/compte';
import { creerEtPublier } from '../api/creationDemande';
import type { AdressesCreees, Resultat } from '../api/creationDemande';
import { schemaUrgence } from '../api/schemas';
import type { Adresse } from '../api/schemas';
import { useAnnoncer } from '../composants/annonce';
import {
  ChampsProbleme,
  ChampsQuandEtOu,
  MetierDuBesoin,
  NOUVELLE,
} from '../composants/ChampsDemande';
import { Donnees } from '../composants/Donnees';
import { FormulaireEnEtapes } from '../composants/FormulaireEnEtapes';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { choix, eurosFacultatif, jourFutur, photos, precisionMetier, texte } from '../regles';
import { textes } from '../textes';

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

type Valeurs = z.output<typeof avecAdresseConnue> | z.output<typeof avecNouvelleAdresse>;

export function NouvelleDemande() {
  const adresses = useQuery({ queryKey: ['adresses'], queryFn: lireAdresses });
  return (
    <Page titre={t.titre} classe="page-etroite">
      <Donnees requete={adresses}>{(liste) => <FormulaireDemande adresses={liste} />}</Donnees>
    </Page>
  );
}

function FormulaireDemande({ adresses }: { adresses: Adresse[] }) {
  const parDefaut = adresses.find((adresse) => adresse.parDefaut) ?? adresses[0];
  const [choisie, setChoisie] = useState(String(parDefaut?.id ?? NOUVELLE));
  const creer = useCreation();
  const schema = choisie === NOUVELLE ? avecNouvelleAdresse : avecAdresseConnue;
  const etat = useFormulaire<typeof avecAdresseConnue | typeof avecNouvelleAdresse>(schema, creer);
  const etapes = etapesDemande({ adresses, choisie, surChoix: setChoisie });
  return <FormulaireEnEtapes etat={etat} etapes={etapes} envoi={t.envoyer} />;
}

const etapesDemande = (adresse: Parameters<typeof ChampsQuandEtOu>[0]) => [
  { titre: t.etapeMetier, schema: metier, contenu: <MetierDuBesoin />, suite: t.suiteMetier },
  { titre: t.etapeProbleme, schema: probleme, contenu: <ChampsProbleme />, suite: t.suiteProbleme },
  {
    titre: t.etapeQuandOu,
    schema: adresse.choisie === NOUVELLE ? nouvelleAdresse : adresseConnue,
    contenu: <ChampsQuandEtOu {...adresse} />,
  },
];

function useCreation() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const [creees] = useState<AdressesCreees>(() => new Map());
  return async ({ photos: choisies, ...valeurs }: Valeurs) => {
    const { adresse, besoin: saisi } = separer(valeurs);
    const resultat = await creerEtPublier({ besoin: saisi, adresse, photos: choisies }, creees);
    annoncer(bilan(resultat), { chemin: `/demandes/${resultat.id}` });
    await naviguer(`/demandes/${resultat.id}`);
  };
}

/** Sépare l'adresse, connue ou saisie, du reste de la demande. */
function separer(valeurs: Omit<Valeurs, 'photos'>) {
  const lues = valeurs as Valeurs;
  if ('adresseId' in lues) {
    const { adresseId, ...reste } = lues;
    return { adresse: adresseId, besoin: avecBudget(reste) };
  }
  const { rue, codePostal, ville, ...reste } = lues;
  return { adresse: { rue, codePostal, ville }, besoin: avecBudget(reste) };
}

/** Le serveur garde une fourchette : un seul budget en donne les deux bornes. */
function avecBudget<T extends { budgetCentimes: number | null }>({ budgetCentimes, ...reste }: T) {
  return { ...reste, budgetMinCentimes: budgetCentimes, budgetMaxCentimes: budgetCentimes };
}

function bilan({ publiee, photosRefusees }: Resultat): string {
  if (publiee) return textes.demandes.publiee;
  if (photosRefusees.length > 0) return t.photosRefusees(photosRefusees.join(', '));
  return t.publicationImpossible;
}
