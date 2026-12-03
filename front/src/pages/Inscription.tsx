import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { inscrire } from '../api/compte';
import { ACCUEILS, useActionsSession, useSession } from '../auth/session';
import { useAnnoncer } from '../composants/annonce';
import { Champ } from '../composants/Champ';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { email, nouveauMotDePasse, texte, texteFacultatif } from '../regles';
import { textes } from '../textes';

const { inscription } = textes;

const schema = z.object({
  role: z.enum(['CLIENT', 'ARTISAN']),
  prenom: texte(100),
  nom: texte(100),
  telephone: texteFacultatif(20),
  email,
  motDePasse: nouveauMotDePasse,
});

export function Inscription() {
  const { data: utilisateur } = useSession();
  if (utilisateur) return <Navigate to={ACCUEILS[utilisateur.role]} replace />;
  return (
    <Page titre={inscription.titre}>
      <FormulaireInscription />
      <p>
        {inscription.dejaCompte} <Link to="/connexion">{textes.navigation.connexion}</Link>
      </p>
    </Page>
  );
}

function FormulaireInscription() {
  const etat = useFormulaire(schema, useCreation());
  return (
    <Formulaire etat={etat} envoi={inscription.envoyer}>
      <ChoixRole />
      <div className="cote-a-cote">
        <Champ nom="prenom" etiquette={inscription.prenom} autoComplete="given-name" />
        <Champ nom="nom" etiquette={inscription.nom} autoComplete="family-name" />
      </div>
      <Telephone />
      <Identifiants />
    </Formulaire>
  );
}

function Telephone() {
  return (
    <Champ
      nom="telephone"
      type="tel"
      etiquette={inscription.telephone}
      aide={inscription.telephoneAide}
      autoComplete="tel"
      facultatif
    />
  );
}

function Identifiants() {
  return (
    <>
      <Champ nom="email" type="email" etiquette={inscription.email} autoComplete="username" />
      <Champ
        nom="motDePasse"
        type="password"
        etiquette={inscription.motDePasse}
        aide={inscription.motDePasseAide}
        autoComplete="new-password"
      />
    </>
  );
}

function ChoixRole() {
  const artisan = useSearchParams()[0].get('role') === 'artisan';
  return (
    <fieldset>
      <legend>{inscription.role}</legend>
      <label className="option">
        <input type="radio" name="role" value="CLIENT" defaultChecked={!artisan} />
        {inscription.client}
      </label>
      <label className="option">
        <input type="radio" name="role" value="ARTISAN" defaultChecked={artisan} />
        {inscription.artisan}
      </label>
    </fieldset>
  );
}

/** Crée le compte puis ouvre la session. Si seule la connexion échoue, le compte existe : on le dit. */
function useCreation() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const { ouvrir } = useActionsSession();
  return async (valeurs: z.output<typeof schema>) => {
    await inscrire(valeurs);
    try {
      await ouvrir(valeurs.email, valeurs.motDePasse);
      annoncer(inscription.bienvenue, { chemin: ACCUEILS[valeurs.role] });
    } catch {
      annoncer(inscription.compteCree, { chemin: '/connexion' });
      await naviguer('/connexion');
    }
  };
}
