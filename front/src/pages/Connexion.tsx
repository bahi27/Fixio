import { Link, Navigate, useLocation } from 'react-router-dom';
import { z } from 'zod';
import { ACCUEILS, useActionsSession, useSession } from '../auth/session';
import { Champ, ChampMotDePasse } from '../composants/Champ';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { texte } from '../regles';
import { textes } from '../textes';

const { connexion } = textes;

const schema = z.object({
  email: texte(255),
  motDePasse: z.string().min(1, textes.erreurs.obligatoire),
});

/** Page privée demandée avant la connexion, s'il y en a une. */
const schemaEtat = z.object({ retour: z.string().startsWith('/') });

export function Connexion() {
  const { data: utilisateur } = useSession();
  const etat = schemaEtat.safeParse(useLocation().state);
  const retour = etat.success ? etat.data.retour : null;
  if (utilisateur) return <Navigate to={retour ?? ACCUEILS[utilisateur.role]} replace />;
  return (
    <Page titre={connexion.titre} classe="page-etroite">
      {retour && <p className="information">{textes.erreurs.sessionExpiree}</p>}
      <FormulaireConnexion />
      <p className="lien-bas">
        <Link to="/mot-de-passe-oublie">{connexion.oublie}</Link>
      </p>
      <p className="lien-bas">
        {connexion.pasDeCompte} <Link to="/inscription">{textes.navigation.inscription}</Link>
      </p>
    </Page>
  );
}

export function FormulaireConnexion() {
  const { ouvrir } = useActionsSession();
  const etat = useFormulaire(schema, ({ email, motDePasse }) => ouvrir(email, motDePasse));
  return (
    <Formulaire etat={etat} envoi={connexion.envoyer}>
      <Champ nom="email" type="email" etiquette={connexion.email} autoComplete="username" />
      <ChampMotDePasse
        nom="motDePasse"
        etiquette={connexion.motDePasse}
        autoComplete="current-password"
      />
    </Formulaire>
  );
}
