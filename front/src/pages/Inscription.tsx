import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { inscrire } from '../api/compte';
import { ACCUEILS, useActionsSession, useSession } from '../auth/session';
import { useAnnoncer } from '../composants/annonce';
import { Champ, ChampMotDePasse } from '../composants/Champ';
import { Etape } from '../composants/Etape';
import { Formulaire } from '../composants/Formulaire';
import { Icone } from '../composants/Icone';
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
    <Page titre={inscription.titre} classe="page-etroite">
      <FormulaireInscription />
      <p className="lien-bas">
        {inscription.dejaCompte} <Link to="/connexion">{textes.navigation.connexion}</Link>
      </p>
    </Page>
  );
}

/** Six champs : trois étapes numérotées, dans une seule page. */
function FormulaireInscription() {
  const etat = useFormulaire(schema, useCreation());
  return (
    <Formulaire etat={etat} envoi={inscription.envoyer}>
      <ChoixRole />
      <Etape numero={2} titre={inscription.coordonnees}>
        <Champ nom="prenom" etiquette={inscription.prenom} autoComplete="given-name" />
        <Champ nom="nom" etiquette={inscription.nom} autoComplete="family-name" />
        <Telephone />
      </Etape>
      <Etape numero={3} titre={inscription.identifiants}>
        <Identifiants />
      </Etape>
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
      <ChampMotDePasse
        nom="motDePasse"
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
    <Etape numero={1} titre={inscription.role} obligatoire>
      <div
        className="options-cartes"
        role="radiogroup"
        aria-label={inscription.role}
        aria-required="true"
      >
        <OptionRole valeur="CLIENT" coche={!artisan} />
        <OptionRole valeur="ARTISAN" coche={artisan} />
      </div>
    </Etape>
  );
}

function OptionRole({ valeur, coche }: { valeur: 'CLIENT' | 'ARTISAN'; coche: boolean }) {
  const client = valeur === 'CLIENT';
  return (
    <label className="option-carte">
      <input type="radio" name="role" value={valeur} defaultChecked={coche} required />
      <span className="pastille-icone">
        <Icone nom={client ? 'demandes' : 'outil'} />
      </span>
      <span>
        {client ? inscription.client : inscription.artisan}
        <small>{client ? inscription.clientAide : inscription.artisanAide}</small>
      </span>
    </label>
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
