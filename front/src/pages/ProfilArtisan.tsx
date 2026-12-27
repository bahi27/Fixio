import { useQuery } from '@tanstack/react-query';
import { demanderReexamen, lireProfil } from '../api/artisan';
import type { ProfilArtisan as Profil } from '../api/schemas';
import { Action } from '../composants/Action';
import { Avatar } from '../composants/Avatar';
import { AvisRecus } from '../composants/AvisRecus';
import { CreationProfil } from '../composants/CreationProfil';
import { Details } from '../composants/Details';
import { DocumentsVerification } from '../composants/DocumentsVerification';
import { Donnees } from '../composants/Donnees';
import { useMetiers } from '../composants/metiers';
import { MetiersArtisan } from '../composants/MetiersArtisan';
import { MoyensPaiementArtisan } from '../composants/MoyensPaiementArtisan';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { textes } from '../textes';

const { profil: t } = textes;

export function ProfilArtisan() {
  const requete = useQuery({ queryKey: ['profil-artisan'], queryFn: lireProfil });
  return (
    <PageDeSection>
      <Donnees requete={requete}>
        {(profil) => (profil ? <Fiche profil={profil} /> : <CreationProfil />)}
      </Donnees>
    </PageDeSection>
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
      <MoyensPaiementArtisan choisis={profil.moyensPaiement} />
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
      {refuse && <Reexamen profil={profil} />}
      {profil.statutVerification !== 'VERIFIE' && (
        <DocumentsVerification envoiPossible={profil.statutVerification === 'EN_ATTENTE'} />
      )}
    </>
  );
}

function Reexamen({ profil }: { profil: Profil }) {
  return (
    <>
      <p className="discret">{t.reexamenAide}</p>
      <Action
        libelle={t.reexamen}
        action={demanderReexamen}
        reussite={t.reexamenDemande}
        // Sans métier, l'action principale est d'en ajouter un : un seul bouton principal.
        apparence={profil.specialites.length > 0 ? 'principal' : 'secondaire'}
      />
    </>
  );
}

function Informations({ profil }: { profil: Profil }) {
  return (
    <Details
      lignes={[
        [t.siretEnregistre, profil.numeroSiret],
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
