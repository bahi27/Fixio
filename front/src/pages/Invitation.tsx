import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { accepterInvitation, lireInvitation } from '../api/compte';
import type { Invitation as Fiche } from '../api/schemas';
import { useActionsSession, useSession } from '../auth/session';
import { useAnnoncer } from '../composants/annonce';
import { Champ } from '../composants/Champ';
import { Details } from '../composants/Details';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { nomMetier, useMetiers } from '../composants/metiers';
import { TarifEtExperience } from '../composants/MetiersArtisan';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { annees, email, euros, nouveauMotDePasse, texte } from '../regles';
import { textes } from '../textes';
import { Identifiants } from './Inscription';
import { useJetonDuLien } from './jetonDuLien';

const { invitation: t, inscription, profil, legal } = textes;

const schema = z.object({
  tarifHoraireIndicatifCentimes: euros,
  anneesExperience: annees,
  prenom: texte(100),
  nom: texte(100),
  email,
  motDePasse: nouveauMotDePasse,
});

/** Page ouverte par l'artisan avec le lien reçu par SMS. */
export function Invitation() {
  const jeton = useJetonDuLien();
  const { data: utilisateur } = useSession();
  return (
    <Page titre={t.titre} classe="page-etroite">
      {!jeton && <p className="information">{t.lienAbsent}</p>}
      {jeton && utilisateur && <p className="information">{t.dejaConnecte}</p>}
      {jeton && !utilisateur && <Confirmation jeton={jeton} />}
    </Page>
  );
}

function Confirmation({ jeton }: { jeton: string }) {
  const requete = useQuery({
    queryKey: ['invitation', jeton],
    queryFn: () => lireInvitation(jeton),
    staleTime: Infinity,
  });
  return (
    <Donnees requete={requete}>
      {(fiche) => (
        <>
          <FichePreparee fiche={fiche} />
          <CreationCompte jeton={jeton} />
        </>
      )}
    </Donnees>
  );
}

function FichePreparee({ fiche }: { fiche: Fiche }) {
  const metiers = useMetiers().data;
  return (
    <section>
      <p>{t.aide}</p>
      <h2>{t.fiche}</h2>
      <Details
        lignes={[
          [profil.nomAffichage, fiche.nomAffichage],
          [profil.siret, fiche.numeroSiret],
          [profil.metier, nomMetier(metiers, fiche.specialiteId)],
          [profil.ville, fiche.villeIntervention],
          [inscription.telephone, fiche.telephone],
        ]}
      />
      <p className="discret">{t.erreur}</p>
    </section>
  );
}

function CreationCompte({ jeton }: { jeton: string }) {
  const etat = useFormulaire(schema, useAcceptation(jeton));
  return (
    <Formulaire etat={etat} envoi={t.envoyer}>
      <TarifEtExperience />
      <Champ nom="prenom" etiquette={inscription.prenom} autoComplete="given-name" />
      <Champ nom="nom" etiquette={inscription.nom} autoComplete="family-name" />
      <Identifiants />
      <Conditions />
    </Formulaire>
  );
}

/** Ouvertes dans un autre onglet : la saisie en cours n'est pas perdue. */
const Conditions = () => (
  <p className="discret">
    {t.conditionsAvant}
    <Link to="/cgu" target="_blank">
      {legal.cgu}
    </Link>
    {t.conditionsEt}
    <Link to="/confidentialite" target="_blank">
      {legal.confidentialite}
    </Link>
    .
  </p>
);

/** Si seule la connexion échoue, le compte existe et le lien ne sert plus : on le dit. */
function useAcceptation(jeton: string) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const { ouvrir } = useActionsSession();
  return async (valeurs: z.output<typeof schema>) => {
    await accepterInvitation({ jeton, ...valeurs });
    try {
      await ouvrir(valeurs.email, valeurs.motDePasse);
      annoncer(t.fait, { chemin: '/artisan/profil' });
      await naviguer('/artisan/profil', { replace: true });
    } catch {
      annoncer(inscription.compteCree, { chemin: '/connexion' });
      await naviguer('/connexion', { replace: true });
    }
  };
}
