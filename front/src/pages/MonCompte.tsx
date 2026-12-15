import { useMutation, useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { CHEMIN_EXPORT, lireProfil, renvoyerConfirmation, supprimerCompte } from '../api/compte';
import { messageDe } from '../api/erreurs';
import type { Profil } from '../api/schemas';
import { useActionsSession } from '../auth/session';
import { useAnnoncer } from '../composants/annonce';
import { Bouton } from '../composants/Bouton';
import { ChampMotDePasse } from '../composants/Champ';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { PreferencesEmails } from '../composants/PreferencesEmails';
import { useFormulaire } from '../composants/useFormulaire';
import { textes } from '../textes';

const { monCompte: t } = textes;

/** Adresse e-mail, export des données et suppression du compte (client et artisan). */
export function MonCompte() {
  const profil = useQuery({ queryKey: ['profil'], queryFn: lireProfil });
  return (
    <Page titre={t.titre} classe="page-etroite">
      <Donnees requete={profil}>{(lu) => <AdresseEmail profil={lu} />}</Donnees>
      <section aria-labelledby="titre-donnees">
        <h2 id="titre-donnees">{t.donneesTitre}</h2>
        <p>{t.donneesAide}</p>
        <a href={CHEMIN_EXPORT} download className="bouton bouton-secondaire">
          {t.exporter}
        </a>
      </section>
      <PreferencesEmails />
      <Suppression />
    </Page>
  );
}

function AdresseEmail({ profil }: { profil: Profil }) {
  const renvoi = useMutation({ mutationFn: renvoyerConfirmation });
  return (
    <section aria-labelledby="titre-adresse">
      <h2 id="titre-adresse">{t.adresse}</h2>
      <p>{profil.email}</p>
      <p className="information">{profil.emailConfirme ? t.confirmee : t.nonConfirmee}</p>
      {!profil.emailConfirme && !renvoi.isSuccess && (
        <Bouton apparence="secondaire" enCours={renvoi.isPending} onClick={() => renvoi.mutate()}>
          {t.renvoyer}
        </Bouton>
      )}
      {renvoi.isSuccess && <p role="status">{t.renvoye}</p>}
      {renvoi.isError && <p role="alert">{messageDe(renvoi.error)}</p>}
    </section>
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
