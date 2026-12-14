import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { creerProfil, demanderReexamen, enregistrerMetiers, lireProfil } from '../api/artisan';
import type { Metiers } from '../api/metiers';
import type { MetierArtisan, ProfilArtisan as Profil } from '../api/schemas';
import { Action } from '../composants/Action';
import { Avatar } from '../composants/Avatar';
import { AvisRecus } from '../composants/AvisRecus';
import { Champ, ChampLong } from '../composants/Champ';
import { ChampMetier } from '../composants/ChampMetier';
import { Details } from '../composants/Details';
import { DocumentsVerification } from '../composants/DocumentsVerification';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { Icone } from '../composants/Icone';
import { iconeMetier, nomMetier, useMetiers } from '../composants/metiers';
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
      <p className="information">{t.creation}</p>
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
      <EnTeteProfil profil={profil} />
      <Verification profil={profil} />
      <Informations profil={profil} />
      <section>
        <h2>{t.metiersTitre}</h2>
        <p className="discret">{t.metiersAide}</p>
        <Donnees requete={metiers}>
          {(liste) => <MesMetiers metiers={liste} choisis={profil.specialites} />}
        </Donnees>
      </section>
      <AvisRecus />
    </>
  );
}

/** Où en est la vérification ; après un refus, le motif et de quoi demander un nouvel examen. */
function Verification({ profil }: { profil: Profil }) {
  const refuse = profil.statutVerification === 'REFUSE';
  return (
    <>
      <p className="information">{MESSAGES[profil.statutVerification]}</p>
      {refuse && profil.motifRefus && (
        <Details
          lignes={[[t.motifRefus, <span className="texte-libre">{profil.motifRefus}</span>]]}
        />
      )}
      {refuse && <p className="discret">{t.reexamenAide}</p>}
      {refuse && (
        <Action libelle={t.reexamen} action={demanderReexamen} reussite={t.reexamenDemande} />
      )}
      {profil.statutVerification !== 'VERIFIE' && (
        <DocumentsVerification envoiPossible={profil.statutVerification === 'EN_ATTENTE'} />
      )}
    </>
  );
}

function Informations({ profil }: { profil: Profil }) {
  return (
    <Details
      lignes={[
        [t.siret, profil.numeroSiret],
        [t.ville, profil.villeIntervention],
        [t.description, profil.description ?? t.sansDescription],
      ]}
    />
  );
}

function EnTeteProfil({ profil }: { profil: Profil }) {
  return (
    <div className="entete-profil">
      <Avatar nom={profil.nomAffichage} />
      <div>
        <p className="entete-profil-nom">{profil.nomAffichage}</p>
        <Statut valeur={profil.statutVerification} />
      </div>
    </div>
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
  const nom = nomMetier(metiers, metier.specialiteId);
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
    <Formulaire etat={etat} envoi={t.ajouterMetier}>
      <ChampMetier etiquette={t.metier} metiers={metiers} exclus={exclus} />
      <Champ nom="tarifHoraireIndicatifCentimes" etiquette={t.tarif} inputMode="decimal" />
      <Champ nom="anneesExperience" etiquette={t.experience} inputMode="numeric" />
    </Formulaire>
  );
}
