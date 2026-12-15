import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { creerProfil, demanderReexamen, lireProfil } from '../api/artisan';
import type { ProfilArtisan as Profil } from '../api/schemas';
import { Action } from '../composants/Action';
import { Avatar } from '../composants/Avatar';
import { AvisRecus } from '../composants/AvisRecus';
import { Champ, ChampLong } from '../composants/Champ';
import { Details } from '../composants/Details';
import { DocumentsVerification } from '../composants/DocumentsVerification';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { useMetiers } from '../composants/metiers';
import { MetiersArtisan } from '../composants/MetiersArtisan';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { useFormulaire } from '../composants/useFormulaire';
import { nomAffichage, siret, texte, texteFacultatif } from '../regles';
import { textes } from '../textes';

const { profil: t } = textes;

const schemaCreation = z.object({
  nomAffichage: nomAffichage(80),
  numeroSiret: siret,
  villeIntervention: texte(100),
  description: texteFacultatif(2000),
});

export function ProfilArtisan() {
  const requete = useQuery({ queryKey: ['profil-artisan'], queryFn: lireProfil });
  return (
    <PageDeSection>
      <Donnees requete={requete}>
        {(profil) => (profil ? <Fiche profil={profil} /> : <Creation />)}
      </Donnees>
    </PageDeSection>
  );
}

function Creation() {
  const etat = useFormulaire(schemaCreation, creerProfil);
  return (
    <>
      <p className="information">{t.creation}</p>
      <Formulaire etat={etat} envoi={t.envoyer}>
        <ChampsProfil />
      </Formulaire>
    </>
  );
}

function ChampsProfil() {
  return (
    <>
      <Champ
        nom="nomAffichage"
        etiquette={t.nomAffichage}
        aide={t.nomAffichageAide}
        autoComplete="organization"
      />
      <Champ nom="numeroSiret" etiquette={t.siret} aide={t.siretAide} inputMode="numeric" />
      <ChampsPresentation />
    </>
  );
}

function ChampsPresentation() {
  return (
    <>
      <Champ
        nom="villeIntervention"
        etiquette={t.ville}
        aide={t.villeAide}
        autoComplete="address-level2"
      />
      <ChampLong
        nom="description"
        etiquette={t.description}
        aide={t.descriptionAide}
        maxLength={2000}
        facultatif
      />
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
          {(liste) => <MetiersArtisan metiers={liste} choisis={profil.specialites} />}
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
