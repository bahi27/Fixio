import { useSearchParams } from 'react-router-dom';
import { schemaUrgence } from '../api/schemas';
import type { Adresse } from '../api/schemas';
import { jourDans } from '../format';
import { textes } from '../textes';
import { Champ, ChampListe, ChampLong } from './Champ';
import { ChampMetier } from './ChampMetier';
import { ChampPhotos } from './ChampPhotos';
import { Donnees } from './Donnees';
import { useMetiers } from './metiers';

const { nouvelleDemande: t } = textes;

/** Choix d'adresse qui ouvre la saisie d'une nouvelle. */
export const NOUVELLE = 'nouvelle';

/** Choisi avant d'arriver : `?metier=12` depuis la recherche, `?domaine=1` depuis l'accueil. */
function useChoixDAvance() {
  const [parametres] = useSearchParams();
  return {
    choisi: parametres.get('metier') ?? '',
    domaine: Number(parametres.get('domaine')),
  };
}

/** Étape 1 : le métier de l'artisan qu'il faut. */
export function MetierDuBesoin() {
  const metiers = useMetiers();
  const choix = useChoixDAvance();
  return (
    <Donnees requete={metiers}>
      {(liste) => (
        <ChampMetier
          etiquette={t.metier}
          precision={t.precisionMetier}
          aide={t.metierAide}
          metiers={liste}
          {...choix}
        />
      )}
    </Donnees>
  );
}

/** Étape 2 : le problème, avec ses mots, et des photos si on veut. */
export function ChampsProbleme() {
  return (
    <>
      <Champ nom="titre" etiquette={t.champTitre} aide={t.champTitreAide} maxLength={120} />
      <ChampLong
        nom="description"
        etiquette={t.description}
        aide={t.descriptionAide}
        maxLength={5000}
      />
      <ChampPhotos />
    </>
  );
}

/** Étape 3 : quand, où, et le budget, facultatif. */
export function ChampsQuandEtOu(proprietes: ChoixAdresse) {
  return (
    <>
      <ChampDate />
      <ChampUrgence />
      <ChampsAdresse {...proprietes} />
      <Champ
        nom="budgetCentimes"
        etiquette={t.budgetUnique}
        aide={t.budgetAide}
        inputMode="decimal"
        facultatif
      />
    </>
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

function ChampsAdresse(proprietes: ChoixAdresse) {
  return (
    <fieldset className="groupe-adresse">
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
      <Champ nom="codePostal" etiquette={t.codePostal} autoComplete="postal-code" />
      <Champ nom="ville" etiquette={t.ville} autoComplete="address-level2" />
    </>
  );
}
