import { useState } from 'react';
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

const { inscription, erreurs } = textes;

type Role = 'CLIENT' | 'ARTISAN';

/** Le client peut taire son numéro ; l'artisan le donne, pour que son client puisse l'appeler. */
const schema = z
  .object({
    role: z.enum(['CLIENT', 'ARTISAN']),
    prenom: texte(100),
    nom: texte(100),
    telephone: texteFacultatif(20),
    email,
    motDePasse: nouveauMotDePasse,
  })
  .refine(({ role, telephone }) => role === 'CLIENT' || telephone, {
    path: ['telephone'],
    error: erreurs.telephoneArtisan,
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

/** Trois étapes numérotées, dans une seule page. Qui dépose une demande est client : pas de choix. */
export function FormulaireInscription({ clientSeulement = false }: { clientSeulement?: boolean }) {
  const etat = useFormulaire(schema, useCreation());
  const [role, setRole] = useState<Role>(useRoleDuLien());
  const debut = clientSeulement ? 1 : 2;
  return (
    <Formulaire etat={etat} envoi={inscription.envoyer}>
      {clientSeulement ? (
        <input type="hidden" name="role" value="CLIENT" />
      ) : (
        <ChoixRole role={role} choisir={setRole} />
      )}
      <Etape numero={debut} titre={inscription.coordonnees}>
        <Coordonnees telephoneFacultatif={role === 'CLIENT'} />
      </Etape>
      <Etape numero={debut + 1} titre={inscription.identifiants}>
        <Identifiants />
      </Etape>
    </Formulaire>
  );
}

/** L'accueil choisit d'avance : `?role=artisan`. */
const useRoleDuLien = (): Role =>
  useSearchParams()[0].get('role') === 'artisan' ? 'ARTISAN' : 'CLIENT';

function Coordonnees({ telephoneFacultatif }: { telephoneFacultatif: boolean }) {
  return (
    <>
      <Champ nom="prenom" etiquette={inscription.prenom} autoComplete="given-name" />
      <Champ nom="nom" etiquette={inscription.nom} autoComplete="family-name" />
      <Champ
        nom="telephone"
        type="tel"
        etiquette={inscription.telephone}
        aide={telephoneFacultatif ? inscription.telephoneAide : inscription.telephoneAideArtisan}
        autoComplete="tel"
        facultatif={telephoneFacultatif}
      />
    </>
  );
}

export function Identifiants() {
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

interface Choix {
  role: Role;
  choisir: (role: Role) => void;
}

function ChoixRole({ role, choisir }: Choix) {
  return (
    <Etape numero={1} titre={inscription.role} obligatoire>
      <div
        className="options-cartes"
        role="radiogroup"
        aria-label={inscription.role}
        aria-required="true"
      >
        <OptionRole valeur="CLIENT" role={role} choisir={choisir} />
        <OptionRole valeur="ARTISAN" role={role} choisir={choisir} />
      </div>
    </Etape>
  );
}

function OptionRole({ valeur, role, choisir }: Choix & { valeur: Role }) {
  return (
    <label className="option-carte">
      <input
        type="radio"
        name="role"
        required
        value={valeur}
        checked={role === valeur}
        onChange={() => choisir(valeur)}
      />
      <DescriptionRole client={valeur === 'CLIENT'} />
    </label>
  );
}

const DescriptionRole = ({ client }: { client: boolean }) => (
  <>
    <span className="pastille-icone">
      <Icone nom={client ? 'demandes' : 'outil'} />
    </span>
    <span>
      {client ? inscription.client : inscription.artisan}
      <small>{client ? inscription.clientAide : inscription.artisanAide}</small>
    </span>
  </>
);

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
