import { useSearchParams } from 'react-router-dom';
import { schemaUrgence } from '../api/schemas';
import type { Adresse } from '../api/schemas';
import { jourDans } from '../format';
import { textes } from '../textes';
import { Champ, ChampListe, ChampLong } from './Champ';
import { ChampMetier } from './ChampMetier';
import { Donnees } from './Donnees';
import { Etape } from './Etape';
import { useMetiers } from './metiers';

const { nouvelleDemande: t } = textes;

/** Choix d'adresse qui ouvre la saisie d'une nouvelle. */
export const NOUVELLE = 'nouvelle';

export function ChampPhotos() {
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

/** Choisi avant d'arriver : `?metier=12` depuis la recherche, `?domaine=1` depuis l'accueil. */
function useChoixDAvance() {
  const [parametres] = useSearchParams();
  return {
    choisi: parametres.get('metier') ?? '',
    domaine: Number(parametres.get('domaine')),
  };
}

export function ChampsBesoin() {
  const metiers = useMetiers();
  const choix = useChoixDAvance();
  return (
    <Etape numero={1} titre={t.etapeBesoin}>
      <Champ nom="titre" etiquette={t.champTitre} aide={t.champTitreAide} maxLength={120} />
      <Donnees requete={metiers}>
        {(liste) => (
          <ChampMetier etiquette={t.metier} aide={t.metierAide} metiers={liste} {...choix} />
        )}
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

export function ChampsBudget() {
  return (
    <Etape numero={2} titre={t.etapeBudget}>
      <Champ nom="budgetMinCentimes" etiquette={t.budgetMin} inputMode="decimal" />
      <Champ
        nom="budgetMaxCentimes"
        etiquette={t.budgetMax}
        aide={t.budgetAide}
        inputMode="decimal"
      />
      <ChampDate />
      <ChampUrgence />
    </Etape>
  );
}

function ChampDate() {
  return (
    <Champ
      nom="dateInterventionSouhaitee"
      type="date"
      etiquette={t.date}
      aide={t.dateAide}
      min={jourDans(1)}
    />
  );
}

function ChampUrgence() {
  return (
    <ChampListe nom="urgence" etiquette={t.urgence} aide={t.urgenceAide} defaultValue="NORMALE">
      {schemaUrgence.options.map((urgence) => (
        <option key={urgence} value={urgence}>
          {textes.urgences[urgence]}
        </option>
      ))}
    </ChampListe>
  );
}

interface ChoixAdresse {
  adresses: Adresse[];
  choisie: string;
  surChoix: (valeur: string) => void;
}

export function ChampsAdresse(proprietes: ChoixAdresse) {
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
