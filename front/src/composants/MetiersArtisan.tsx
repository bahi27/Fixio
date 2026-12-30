import { z } from 'zod';
import { enregistrerMetiers } from '../api/artisan';
import type { Metiers } from '../api/metiers';
import type { MetierArtisan } from '../api/schemas';
import { formaterPrix } from '../format';
import { annees, choix, euros, precisionMetier } from '../regles';
import { textes } from '../textes';
import { Action } from './Action';
import { Champ } from './Champ';
import { ChampMetier } from './ChampMetier';
import { Formulaire } from './Formulaire';
import { Icone } from './Icone';
import { iconeMetier, nomMetier } from './metiers';
import { useFormulaire } from './useFormulaire';

const { profil: t } = textes;

const schemaMetier = z.object({
  specialiteId: choix,
  tarifHoraireIndicatifCentimes: euros,
  anneesExperience: annees,
  precisionMetier,
});

interface ChoixMetiers {
  metiers: Metiers;
  choisis: MetierArtisan[];
}

export function MetiersArtisan({ metiers, choisis }: ChoixMetiers) {
  return (
    <>
      {choisis.length === 0 && <p className="vide">{t.metiersVide}</p>}
      <ul className="grille grille-metiers">
        {choisis.map((metier) => (
          <li key={metier.specialiteId} className="metier-choisi">
            <Metier metier={metier} metiers={metiers} choisis={choisis} />
          </li>
        ))}
      </ul>
      <AjoutMetier key={choisis.length} metiers={metiers} choisis={choisis} />
    </>
  );
}

function Metier({ metier, metiers, choisis }: ChoixMetiers & { metier: MetierArtisan }) {
  const nom = nomMetier(metiers, metier.specialiteId, metier.precisionMetier);
  const tarif = formaterPrix(metier.tarifHoraireIndicatifCentimes);
  return (
    <>
      <span className="pastille-icone">
        <Icone nom={iconeMetier(metiers, metier.specialiteId)} />
      </span>
      <div className="metier-choisi-texte">
        <h3>{nom}</h3>
        <p className="discret">{t.detailMetier(tarif, metier.anneesExperience)}</p>
      </div>
      <Retrait nom={nom} restants={choisis.filter((autre) => autre !== metier)} />
    </>
  );
}

function Retrait({ nom, restants }: { nom: string; restants: MetierArtisan[] }) {
  return (
    <Action
      libelle={t.retirerCourt}
      nomComplet={t.retirerMetier(nom)}
      apparence="danger"
      action={() => enregistrerMetiers(restants)}
      reussite={t.metiersEnregistres}
    />
  );
}

function AjoutMetier({ metiers, choisis }: ChoixMetiers) {
  const etat = useFormulaire(schemaMetier, (metier) => enregistrerMetiers([...choisis, metier]));
  const exclus = choisis.map(({ specialiteId }) => specialiteId);
  return (
    <Formulaire
      etat={etat}
      envoi={t.ajouterMetier}
      apparence={choisis.length > 0 ? 'secondaire' : 'principal'}
    >
      <ChampMetier
        etiquette={t.metier}
        precision={t.precisionMetier}
        metiers={metiers}
        exclus={exclus}
      />
      <TarifEtExperience />
    </Formulaire>
  );
}

export function TarifEtExperience() {
  return (
    <>
      <Champ
        nom="tarifHoraireIndicatifCentimes"
        etiquette={t.tarif}
        aide={t.tarifAide}
        inputMode="decimal"
      />
      <Champ
        nom="anneesExperience"
        etiquette={t.experience}
        aide={t.experienceAide}
        inputMode="numeric"
      />
    </>
  );
}
