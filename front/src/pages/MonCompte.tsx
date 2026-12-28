import { useMutation, useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import {
  CHEMIN_EXPORT,
  lireAdresses,
  lireProfil,
  renvoyerConfirmation,
  supprimerCompte,
} from '../api/compte';
import { messageDe } from '../api/erreurs';
import type { Adresse, Profil } from '../api/schemas';
import { useActionsSession, useSession } from '../auth/session';
import { useAnnoncer } from '../composants/annonce';
import { Avatar } from '../composants/Avatar';
import { Bouton } from '../composants/Bouton';
import { ChampMotDePasse } from '../composants/Champ';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import {
  FormulaireAdresse,
  FormulaireEmail,
  FormulaireMotDePasse,
  FormulaireTelephone,
} from '../composants/FormulairesCompte';
import { LigneModifiable } from '../composants/LigneModifiable';
import { Page } from '../composants/Page';
import { PhotoProfil } from '../composants/PhotoProfil';
import { PreferencesEmails } from '../composants/PreferencesEmails';
import { useFormulaire } from '../composants/useFormulaire';
import { textes } from '../textes';

const { monCompte: t } = textes;

/** Informations modifiables une à une, e-mails reçus, export et suppression (client et artisan). */
export function MonCompte() {
  const profil = useQuery({ queryKey: ['profil'], queryFn: lireProfil });
  return (
    <Page titre={t.titre} classe="page-etroite">
      <Donnees requete={profil}>{(lu) => <Informations profil={lu} />}</Donnees>
      <PreferencesEmails />
      <section aria-labelledby="titre-donnees" className="carte">
        <h2 id="titre-donnees">{t.donneesTitre}</h2>
        <p>{t.donneesAide}</p>
        <a href={CHEMIN_EXPORT} download className="bouton bouton-secondaire">
          {t.exporter}
        </a>
      </section>
      <Suppression />
    </Page>
  );
}

function Informations({ profil }: { profil: Profil }) {
  const nom = `${profil.prenom} ${profil.nom}`;
  return (
    <>
      <div className="identite-compte">
        <Avatar nom={nom} photo={profil.photo} taille="grand" />
        <div>
          <p className="identite-compte-nom">{nom}</p>
          <PhotoProfil presente={profil.photo !== null} />
        </div>
      </div>
      <section aria-labelledby="titre-informations" className="carte informations-compte">
        <h2 id="titre-informations">{t.informations}</h2>
        <LignesInformations profil={profil} />
      </section>
    </>
  );
}

function LignesInformations({ profil }: { profil: Profil }) {
  return (
    <ul className="lignes-modifiables">
      <LigneModifiable etiquette={t.email} valeur={<Email profil={profil} />}>
        <FormulaireEmail />
      </LigneModifiable>
      <LigneTelephone profil={profil} />
      {profil.role === 'CLIENT' && <LigneAdresse />}
      <LigneModifiable etiquette={t.motDePasseLigne} valeur="••••••••••••">
        <FormulaireMotDePasse />
      </LigneModifiable>
    </ul>
  );
}

/** La session porte le téléphone à jour : il change sans recharger le profil. */
function LigneTelephone({ profil }: { profil: Profil }) {
  const telephone = useSession().data?.telephone ?? profil.telephone;
  return (
    <LigneModifiable etiquette={textes.inscription.telephone} valeur={telephone ?? t.aucun}>
      <FormulaireTelephone />
    </LigneModifiable>
  );
}

function LigneAdresse() {
  const adresses = useQuery({ queryKey: ['adresses'], queryFn: lireAdresses });
  const principale = adresses.data?.find((a) => a.parDefaut) ?? adresses.data?.[0];
  return (
    <LigneModifiable
      etiquette={t.adresseLigne}
      valeur={principale ? enLigne(principale) : t.aucune}
    >
      <FormulaireAdresse />
    </LigneModifiable>
  );
}

const enLigne = ({ rue, codePostal, ville }: Adresse) => `${rue}, ${codePostal} ${ville}`;

function Email({ profil }: { profil: Profil }) {
  const renvoi = useMutation({ mutationFn: renvoyerConfirmation });
  return (
    <>
      {profil.email}
      {!profil.emailConfirme && <span className="information">{t.nonConfirmee}</span>}
      {!profil.emailConfirme && !renvoi.isSuccess && (
        <Bouton apparence="secondaire" enCours={renvoi.isPending} onClick={() => renvoi.mutate()}>
          {t.renvoyer}
        </Bouton>
      )}
      {renvoi.isSuccess && <span role="status">{t.renvoye}</span>}
      {renvoi.isError && <span role="alert">{messageDe(renvoi.error)}</span>}
    </>
  );
}

const schemaSuppression = z.object({
  motDePasse: z.string().min(1, textes.erreurs.obligatoire),
});

function Suppression() {
  const etat = useFormulaire(schemaSuppression, useSuppression());
  return (
    <section aria-labelledby="titre-suppression" className="zone-danger">
      <h2 id="titre-suppression">{t.suppressionTitre}</h2>
      <p>{t.suppressionAide}</p>
      <Formulaire etat={etat} envoi={t.supprimer} apparence="danger">
        <ChampMotDePasse
          nom="motDePasse"
          etiquette={t.motDePasse}
          aide={t.motDePasseAide}
          autoComplete="current-password"
        />
      </Formulaire>
    </section>
  );
}

/** Après la suppression, la session n'existe plus : on revient à l'accueil comme un visiteur. */
function useSuppression() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const { oublier } = useActionsSession();
  return async ({ motDePasse }: z.output<typeof schemaSuppression>) => {
    await supprimerCompte(motDePasse);
    annoncer(t.supprime, { chemin: '/' });
    await naviguer('/', { replace: true, flushSync: true });
    oublier();
  };
}
