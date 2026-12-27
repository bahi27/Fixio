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
import { ChampPhotos } from '../composants/ChampPhotos';
import { ChampsAdresse, ChampsBesoin, ChampsBudget, NOUVELLE } from '../composants/ChampsDemande';
import { Donnees } from '../composants/Donnees';
import { Etape } from '../composants/Etape';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { choix, euros, jourFutur, photos, precisionMetier, texte } from '../regles';
import { textes } from '../textes';

const { nouvelleDemande: t, erreurs } = textes;
const PHOTOS_MAX = 5;

const besoin = z.object({
  titre: texte(120),
  specialiteId: choix,
  precisionMetier,
  description: texte(5000),
  budgetMinCentimes: euros,
  budgetMaxCentimes: euros,
  dateInterventionSouhaitee: jourFutur('12:00'),
  urgence: schemaUrgence,
  photos: photos.refine((choisies) => choisies.length <= PHOTOS_MAX, { error: t.tropDePhotos }),
});

const budgetCoherent = (budget: { budgetMinCentimes: number; budgetMaxCentimes: number }) =>
  budget.budgetMinCentimes <= budget.budgetMaxCentimes;
const refusBudget = { path: ['budgetMaxCentimes'], error: erreurs.budgetInverse };

const avecAdresseConnue = besoin.extend({ adresseId: choix }).refine(budgetCoherent, refusBudget);
const avecNouvelleAdresse = besoin
  .extend({ rue: texte(200), codePostal: texte(20), ville: texte(100) })
  .refine(budgetCoherent, refusBudget);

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
  return (
    <Formulaire etat={etat} envoi={t.envoyer}>
      <ChampsBesoin />
      <ChampsBudget />
      <ChampsAdresse adresses={adresses} choisie={choisie} surChoix={setChoisie} />
      <Etape numero={4} titre={t.photos}>
        <ChampPhotos />
      </Etape>
    </Formulaire>
  );
}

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
    return { adresse: adresseId, besoin: reste };
  }
  const { rue, codePostal, ville, ...reste } = lues;
  return { adresse: { rue, codePostal, ville }, besoin: reste };
}

function bilan({ publiee, photosRefusees }: Resultat): string {
  if (publiee) return textes.demandes.publiee;
  if (photosRefusees.length > 0) return t.photosRefusees(photosRefusees.join(', '));
  return t.publicationImpossible;
}
