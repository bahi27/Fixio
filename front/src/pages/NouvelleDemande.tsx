import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { lireAdresses } from '../api/compte';
import { creerEtPublier } from '../api/creationDemande';
import type { AdressesCreees, Resultat } from '../api/creationDemande';
import { schemaUrgence } from '../api/schemas';
import type { Adresse } from '../api/schemas';
import { useAnnoncer } from '../composants/annonce';
import { Champ, ChampListe, ChampLong } from '../composants/Champ';
import { ChampMetier } from '../composants/ChampMetier';
import { Donnees } from '../composants/Donnees';
import { Etape } from '../composants/Etape';
import { Formulaire } from '../composants/Formulaire';
import { useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { jourDans } from '../format';
import { choix, euros, jourFutur, photos, texte } from '../regles';
import { textes } from '../textes';

const { nouvelleDemande: t, erreurs } = textes;
const PHOTOS_MAX = 5;
const NOUVELLE = 'nouvelle';

const besoin = z.object({
  titre: texte(120),
  specialiteId: choix,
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

function ChampPhotos() {
  return (
    <Champ
      nom="photos"
      type="file"
      etiquette={t.photos}
      aide={t.photosAide}
      accept="image/jpeg,image/png,image/webp"
      multiple
      facultatif
    />
  );
}

/** Le métier choisi depuis la recherche arrive dans l'adresse : `?metier=12`. */
function ChampsBesoin() {
  const metiers = useMetiers();
  const choisi = useSearchParams()[0].get('metier') ?? '';
  return (
    <Etape numero={1} titre={t.etapeBesoin}>
      <Champ nom="titre" etiquette={t.champTitre} aide={t.champTitreAide} maxLength={120} />
      <Donnees requete={metiers}>
        {(liste) => <ChampMetier etiquette={t.metier} metiers={liste} choisi={choisi} />}
      </Donnees>
      <ChampLong
        nom="description"
        etiquette={t.description}
        aide={t.descriptionAide}
        maxLength={5000}
      />
    </Etape>
  );
}

function ChampsBudget() {
  return (
    <Etape numero={2} titre={t.etapeBudget}>
      <Champ nom="budgetMinCentimes" etiquette={t.budgetMin} inputMode="decimal" />
      <Champ nom="budgetMaxCentimes" etiquette={t.budgetMax} inputMode="decimal" />
      <Champ nom="dateInterventionSouhaitee" type="date" etiquette={t.date} min={jourDans(1)} />
      <ChampListe nom="urgence" etiquette={t.urgence} defaultValue="NORMALE">
        {schemaUrgence.options.map((urgence) => (
          <option key={urgence} value={urgence}>
            {textes.urgences[urgence]}
          </option>
        ))}
      </ChampListe>
    </Etape>
  );
}

interface ChoixAdresse {
  adresses: Adresse[];
  choisie: string;
  surChoix: (valeur: string) => void;
}

function ChampsAdresse(proprietes: ChoixAdresse) {
  return (
    <Etape numero={3} titre={t.adresse}>
      <p className="discret">{t.adresseAide}</p>
      {proprietes.adresses.length > 0 && <AdressesConnues {...proprietes} />}
      {proprietes.choisie === NOUVELLE && <SaisieAdresse />}
    </Etape>
  );
}

function AdressesConnues({ adresses, choisie, surChoix }: ChoixAdresse) {
  return (
    <ChampListe
      nom="adresseId"
      etiquette={t.adresseChoix}
      value={choisie}
      onChange={(evenement) => surChoix(evenement.target.value)}
    >
      {adresses.map(({ id, rue, codePostal, ville }) => (
        <option key={id} value={id}>{`${rue}, ${codePostal} ${ville}`}</option>
      ))}
      <option value={NOUVELLE}>{t.nouvelleAdresse}</option>
    </ChampListe>
  );
}

function SaisieAdresse() {
  return (
    <>
      <Champ nom="rue" etiquette={t.rue} autoComplete="address-line1" />
      <Champ nom="codePostal" etiquette={t.codePostal} autoComplete="postal-code" />
      <Champ nom="ville" etiquette={t.ville} autoComplete="address-level2" />
    </>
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
