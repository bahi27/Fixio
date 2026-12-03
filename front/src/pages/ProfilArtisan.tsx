import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { creerProfil, enregistrerMetiers, lireProfil } from '../api/artisan';
import type { Metiers } from '../api/metiers';
import type { MetierArtisan, ProfilArtisan as Profil } from '../api/schemas';
import { Action } from '../composants/Action';
import { Champ, ChampLong } from '../composants/Champ';
import { ChampMetier } from '../composants/ChampMetier';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { nomMetier, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { Statut } from '../composants/Statut';
import { useFormulaire } from '../composants/useFormulaire';
import { formaterPrix } from '../format';
import { annees, choix, euros, siret, texte, texteFacultatif } from '../regles';
import { textes } from '../textes';

const { profil: t } = textes;

const schemaCreation = z.object({
  nomAffichage: texte(80),
  numeroSiret: siret,
  villeIntervention: texte(100),
  description: texteFacultatif(2000),
});

const schemaMetier = z.object({
  specialiteId: choix,
  tarifHoraireIndicatifCentimes: euros,
  anneesExperience: annees,
});

export function ProfilArtisan() {
  const requete = useQuery({ queryKey: ['profil-artisan'], queryFn: lireProfil });
  return (
    <Page titre={t.titre}>
      <Donnees requete={requete}>
        {(profil) => (profil ? <Fiche profil={profil} /> : <Creation />)}
      </Donnees>
    </Page>
  );
}

function Creation() {
  const etat = useFormulaire(schemaCreation, creerProfil);
  return (
    <>
      <p>{t.creation}</p>
      <Formulaire etat={etat} envoi={t.envoyer}>
        <Champ nom="nomAffichage" etiquette={t.nomAffichage} autoComplete="organization" />
        <Champ nom="numeroSiret" etiquette={t.siret} aide={t.siretAide} inputMode="numeric" />
        <Champ nom="villeIntervention" etiquette={t.ville} autoComplete="address-level2" />
        <ChampLong nom="description" etiquette={t.description} maxLength={2000} facultatif />
      </Formulaire>
    </>
  );
}

const MESSAGES = { EN_ATTENTE: t.enAttente, VERIFIE: t.verifie, REFUSE: t.refuse };

function Fiche({ profil }: { profil: Profil }) {
  const metiers = useMetiers();
  return (
    <>
      <p className="information">{MESSAGES[profil.statutVerification]}</p>
      <Informations profil={profil} />
      <section>
        <h2>{t.metiersTitre}</h2>
        <p>{t.metiersAide}</p>
        <Donnees requete={metiers}>
          {(liste) => <MesMetiers metiers={liste} choisis={profil.specialites} />}
        </Donnees>
      </section>
    </>
  );
}

function Informations({ profil }: { profil: Profil }) {
  return (
    <Details
      lignes={[
        [t.statut, <Statut key="statut" valeur={profil.statutVerification} />],
        [t.nomAffichage, profil.nomAffichage],
        [t.siret, profil.numeroSiret],
        [t.ville, profil.villeIntervention],
        [t.description, profil.description ?? t.sansDescription],
      ]}
    />
  );
}

interface ChoixMetiers {
  metiers: Metiers;
  choisis: MetierArtisan[];
}

function MesMetiers({ metiers, choisis }: ChoixMetiers) {
  return (
    <>
      {choisis.length === 0 && <p className="vide">{t.metiersVide}</p>}
      <ul className="liste">
        {choisis.map((metier) => (
          <li key={metier.specialiteId} className="carte">
            <Metier metier={metier} metiers={metiers} choisis={choisis} />
          </li>
        ))}
      </ul>
      <AjoutMetier key={choisis.length} metiers={metiers} choisis={choisis} />
    </>
  );
}

function Metier({ metier, metiers, choisis }: ChoixMetiers & { metier: MetierArtisan }) {
  const nom = nomMetier(metiers, metier.specialiteId);
  const tarif = formaterPrix(metier.tarifHoraireIndicatifCentimes);
  return (
    <div className="ligne-titre">
      <div>
        <h3>{nom}</h3>
        <p className="discret">{t.detailMetier(tarif, metier.anneesExperience)}</p>
      </div>
      <Action
        libelle={t.retirerCourt}
        nomComplet={t.retirerMetier(nom)}
        apparence="danger"
        action={() => enregistrerMetiers(choisis.filter((autre) => autre !== metier))}
        reussite={t.metiersEnregistres}
      />
    </div>
  );
}

function AjoutMetier({ metiers, choisis }: ChoixMetiers) {
  const etat = useFormulaire(schemaMetier, (metier) => enregistrerMetiers([...choisis, metier]));
  const exclus = choisis.map(({ specialiteId }) => specialiteId);
  return (
    <Formulaire etat={etat} envoi={t.ajouterMetier}>
      <ChampMetier etiquette={t.metier} metiers={metiers} exclus={exclus} />
      <div className="cote-a-cote">
        <Champ nom="tarifHoraireIndicatifCentimes" etiquette={t.tarif} inputMode="decimal" />
        <Champ nom="anneesExperience" etiquette={t.experience} inputMode="numeric" />
      </div>
    </Formulaire>
  );
}
