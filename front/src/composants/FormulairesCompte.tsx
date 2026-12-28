import { useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { changerEmail, changerMotDePasse, creerAdresse, modifierIdentite } from '../api/compte';
import { CLE_SESSION } from '../api/requetes';
import type { Utilisateur } from '../api/schemas';
import { useActionsSession, useSession } from '../auth/session';
import { email, nouveauMotDePasse, texte, texteFacultatif } from '../regles';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { Champ, ChampMotDePasse } from './Champ';
import { useFermerLigne } from './fermetureLigne';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { monCompte: t, inscription } = textes;
const motDePasseActuel = z.string().min(1, textes.erreurs.obligatoire);

const schemaEmail = z.object({ email, motDePasse: motDePasseActuel });

/** Le lien part à la nouvelle adresse : rien ne change tant qu'il n'est pas suivi. */
function useChangementEmail() {
  const annoncer = useAnnoncer();
  const fermer = useFermerLigne();
  return async (saisie: z.output<typeof schemaEmail>) => {
    await changerEmail(saisie.email, saisie.motDePasse);
    annoncer(t.lienEnvoye(saisie.email));
    fermer();
  };
}

export function FormulaireEmail() {
  const etat = useFormulaire(schemaEmail, useChangementEmail());
  return (
    <Formulaire etat={etat} envoi={t.envoyerLien} apparence="secondaire">
      <Champ nom="email" type="email" etiquette={t.nouvelEmail} autoComplete="email" />
      <ChampMotDePasse
        nom="motDePasse"
        etiquette={t.motDePasse}
        aide={t.motDePasseAide}
        autoComplete="current-password"
      />
    </Formulaire>
  );
}

const telephoneArtisan = z.object({ telephone: texte(20) });
const telephoneClient = z.object({ telephone: texteFacultatif(20) });

/** Lu dans la session, que l'enregistrement met à jour : la ligne change aussitôt. */
export function FormulaireTelephone() {
  const utilisateur = useSession().data;
  return utilisateur ? <SaisieTelephone utilisateur={utilisateur} /> : null;
}

/** Obligatoire pour l'artisan : le client de sa mission doit pouvoir l'appeler. */
function SaisieTelephone({ utilisateur }: { utilisateur: Utilisateur }) {
  const artisan = utilisateur.role === 'ARTISAN';
  const schema = artisan ? telephoneArtisan : telephoneClient;
  const etat = useFormulaire(schema, useEnregistrementTelephone(utilisateur));
  return (
    <Formulaire etat={etat} envoi={t.valider} apparence="secondaire" toutFacultatif={!artisan}>
      <Champ
        nom="telephone"
        type="tel"
        etiquette={inscription.telephone}
        autoComplete="tel"
        defaultValue={utilisateur.telephone ?? ''}
        facultatif={!artisan}
      />
    </Formulaire>
  );
}

function useEnregistrementTelephone(utilisateur: Utilisateur) {
  const fermer = useFermerLigne();
  const requetes = useQueryClient();
  return async ({ telephone }: { telephone: string | null }) => {
    const { email: actuel, nom, prenom } = utilisateur;
    const modifie = await modifierIdentite({ email: actuel, nom, prenom, telephone });
    requetes.setQueryData(CLE_SESSION, modifie);
    fermer();
  };
}

const schemaAdresse = z.object({ rue: texte(200), codePostal: texte(20), ville: texte(100) });

/** Une nouvelle adresse par défaut : l'ancienne reste attachée aux demandes déjà faites. */
function useNouvelleAdresse() {
  const requetes = useQueryClient();
  const fermer = useFermerLigne();
  return async (adresse: z.output<typeof schemaAdresse>) => {
    await creerAdresse(adresse, true);
    await requetes.invalidateQueries({ queryKey: ['adresses'] });
    fermer();
  };
}

export function FormulaireAdresse() {
  const etat = useFormulaire(schemaAdresse, useNouvelleAdresse());
  return (
    <Formulaire etat={etat} envoi={t.valider} apparence="secondaire">
      <Champ nom="rue" etiquette={textes.nouvelleDemande.rue} autoComplete="street-address" />
      <Champ
        nom="codePostal"
        etiquette={textes.nouvelleDemande.codePostal}
        autoComplete="postal-code"
        inputMode="numeric"
      />
      <Champ nom="ville" etiquette={textes.nouvelleDemande.ville} autoComplete="address-level2" />
    </Formulaire>
  );
}

const schemaMotDePasse = z.object({ ancien: motDePasseActuel, nouveau: nouveauMotDePasse });

export function FormulaireMotDePasse() {
  const etat = useFormulaire(schemaMotDePasse, useChangementMotDePasse());
  return (
    <Formulaire etat={etat} envoi={t.changerMotDePasse} apparence="secondaire">
      <ChampMotDePasse nom="ancien" etiquette={t.motDePasse} autoComplete="current-password" />
      <ChampMotDePasse
        nom="nouveau"
        etiquette={t.nouveauMotDePasse}
        aide={inscription.motDePasseAide}
        autoComplete="new-password"
      />
    </Formulaire>
  );
}

/** Toutes les sessions sont fermées par le serveur : on se reconnecte avec le nouveau. */
function useChangementMotDePasse() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const { oublier } = useActionsSession();
  return async ({ ancien, nouveau }: z.output<typeof schemaMotDePasse>) => {
    await changerMotDePasse(ancien, nouveau);
    annoncer(t.motDePasseChange, { chemin: '/connexion' });
    await naviguer('/connexion', { replace: true, flushSync: true });
    oublier();
  };
}
