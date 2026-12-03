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
import { Champ, ChampListe, ChampLong } from '../composants/Champ';
import { ChampMetier } from '../composants/ChampMetier';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { jourDans } from '../format';
import { choix, euros, jourFutur, texte } from '../regles';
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
  photos: z
    .array(z.instanceof(File))
    .transform((fichiers) => fichiers.filter((fichier) => fichier.size > 0))
    .refine((fichiers) => fichiers.length <= PHOTOS_MAX, { error: t.tropDePhotos }),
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
    <Page titre={t.titre}>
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
      <ChampsDate />
      <ChampsAdresse adresses={adresses} choisie={choisie} surChoix={setChoisie} />
      <ChampPhotos />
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

function ChampsBesoin() {
  const metiers = useMetiers();
  return (
    <>
      <Champ nom="titre" etiquette={t.champTitre} aide={t.champTitreAide} maxLength={120} />
      <Donnees requete={metiers}>
        {(liste) => <ChampMetier etiquette={t.metier} metiers={liste} />}
      </Donnees>
      <ChampLong
        nom="description"
        etiquette={t.description}
        aide={t.descriptionAide}
        maxLength={5000}
      />
    </>
  );
}

function ChampsBudget() {
  return (
    <fieldset>
      <legend>{t.budget}</legend>
      <div className="cote-a-cote">
        <Champ nom="budgetMinCentimes" etiquette={t.budgetMin} inputMode="decimal" />
        <Champ nom="budgetMaxCentimes" etiquette={t.budgetMax} inputMode="decimal" />
      </div>
    </fieldset>
  );
}

function ChampsDate() {
  return (
    <div className="cote-a-cote">
      <Champ nom="dateInterventionSouhaitee" type="date" etiquette={t.date} min={jourDans(1)} />
      <ChampListe nom="urgence" etiquette={t.urgence} defaultValue="NORMALE">
        {schemaUrgence.options.map((urgence) => (
          <option key={urgence} value={urgence}>
            {textes.urgences[urgence]}
          </option>
        ))}
      </ChampListe>
    </div>
  );
}

interface ChoixAdresse {
  adresses: Adresse[];
  choisie: string;
  surChoix: (valeur: string) => void;
}

function ChampsAdresse(proprietes: ChoixAdresse) {
  return (
    <fieldset>
      <legend>{t.adresse}</legend>
      <p className="discret">{t.adresseAide}</p>
      {proprietes.adresses.length > 0 && <AdressesConnues {...proprietes} />}
      {proprietes.choisie === NOUVELLE && <SaisieAdresse />}
    </fieldset>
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
      <div className="cote-a-cote">
        <Champ nom="codePostal" etiquette={t.codePostal} autoComplete="postal-code" />
        <Champ nom="ville" etiquette={t.ville} autoComplete="address-level2" />
      </div>
    </>
  );
}

function useCreation() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const [creees] = useState<AdressesCreees>(() => new Map());
  return async ({ photos, ...valeurs }: Valeurs) => {
    const { adresse, besoin: saisi } = separer(valeurs);
    const resultat = await creerEtPublier({ besoin: saisi, adresse, photos }, creees);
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
