import { useQuery } from '@tanstack/react-query';
import { demanderReexamen, lireProfil } from '../api/artisan';
import type { Metiers } from '../api/metiers';
import type { ProfilArtisan as Profil } from '../api/schemas';
import { useSession } from '../auth/session';
import { Action } from '../composants/Action';
import { AttestationAssurance } from '../composants/AttestationAssurance';
import { Avatar } from '../composants/Avatar';
import { AvisRecus } from '../composants/AvisRecus';
import { CreationProfil } from '../composants/CreationProfil';
import { Details } from '../composants/Details';
import { DocumentsVerification } from '../composants/DocumentsVerification';
import { Donnees } from '../composants/Donnees';
import { FormulairePresentation, FormulaireVille } from '../composants/FormulairesProfil';
import { LigneModifiable } from '../composants/LigneModifiable';
import { nomMetier, useMetiers } from '../composants/metiers';
import { MetiersArtisan } from '../composants/MetiersArtisan';
import { MoyensPaiementArtisan } from '../composants/MoyensPaiementArtisan';
import { Note } from '../composants/Note';
import { PageDeSection } from '../composants/PageDeSection';
import { PhotoProfil } from '../composants/PhotoProfil';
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
  return (
    <>
      <div className="profil-grille">
        <section className="carte" aria-label={t.monEntreprise}>
          <EnTeteProfil profil={profil} />
          <Verification profil={profil} />
          <Informations profil={profil} />
        </section>
        <div>
          <AttestationAssurance principale={profil.statutVerification === 'VERIFIE'} />
          <VuParLesClients profil={profil} />
        </div>
      </div>
      <AvisRecus />
    </>
  );
}

function Informations({ profil }: { profil: Profil }) {
  return (
    <ul className="lignes-modifiables">
      <LigneModifiable etiquette={t.description} valeur={profil.description ?? t.sansDescription}>
        <FormulairePresentation profil={profil} />
      </LigneModifiable>
      <LigneMetiers profil={profil} />
      <LigneModifiable etiquette={t.ouJeTravaille} valeur={profil.villeIntervention}>
        <FormulaireVille profil={profil} />
      </LigneModifiable>
      <LigneMoyensPaiement choisis={profil.moyensPaiement} />
    </ul>
  );
}

/** Sans métier, l'artisan ne voit aucune demande : la ligne est déjà ouverte. */
function LigneMetiers({ profil: { specialites } }: { profil: Profil }) {
  const metiers = useMetiers();
  return (
    <LigneModifiable
      etiquette={t.metiersTitre}
      valeur={<Pastilles metiers={metiers.data} choisis={specialites} />}
      ouverteAuDepart={specialites.length === 0}
    >
      <p className="discret">{t.metiersAide}</p>
      <Donnees requete={metiers}>
        {(liste) => <MetiersArtisan metiers={liste} choisis={specialites} />}
      </Donnees>
    </LigneModifiable>
  );
}

interface Choisis {
  metiers: Metiers | undefined;
  choisis: Profil['specialites'];
}

function Pastilles({ metiers, choisis }: Choisis) {
  if (choisis.length === 0) return t.aucunMetier;
  if (!metiers) return '…';
  return (
    <span className="pastilles">
      {choisis.map(({ specialiteId, precisionMetier }) => (
        <span key={specialiteId} className="pastille-texte">
          {nomMetier(metiers, specialiteId, precisionMetier)}
        </span>
      ))}
    </span>
  );
}

function LigneMoyensPaiement({ choisis }: { choisis: Profil['moyensPaiement'] }) {
  const { moyens, profilTitre, aucun } = textes.paiementDirect;
  return (
    <LigneModifiable
      etiquette={profilTitre}
      valeur={choisis.map((moyen) => moyens[moyen]).join(', ') || aucun}
    >
      <MoyensPaiementArtisan choisis={choisis} />
    </LigneModifiable>
  );
}

function VuParLesClients({ profil }: { profil: Profil }) {
  const photo = useSession().data?.photo ?? null;
  return (
    <section aria-labelledby="titre-vue-clients" className="carte">
      <h2 id="titre-vue-clients">{t.vueClients}</h2>
      <div className="vue-clients">
        <Avatar nom={profil.nomAffichage} photo={photo} />
        <div>
          <strong>{profil.nomAffichage}</strong>
          <Note moyenne={profil.noteMoyenne} nombre={profil.nombreAvis} />
        </div>
      </div>
    </section>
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

function EnTeteProfil({ profil }: { profil: Profil }) {
  const photo = useSession().data?.photo ?? null;
  return (
    <div className="entete-profil">
      <Avatar nom={profil.nomAffichage} photo={photo} taille="grand" />
      <div>
        <p className="entete-profil-nom">{profil.nomAffichage}</p>
        <Statut valeur={profil.statutVerification} />
        <p className="discret">{t.numeroPrive(profil.numeroSiret)}</p>
        <PhotoProfil presente={photo !== null} />
      </div>
    </div>
  );
}
