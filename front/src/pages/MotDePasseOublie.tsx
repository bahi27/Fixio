import { useState } from 'react';
import { Link } from 'react-router-dom';
import { z } from 'zod';
import { demanderReinitialisation } from '../api/compte';
import { Champ } from '../composants/Champ';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { email } from '../regles';
import { textes } from '../textes';

const { oubli } = textes;

const schema = z.object({ email });

/** Le message est le même que l'adresse ait un compte ou non. */
export function MotDePasseOublie() {
  const [envoye, setEnvoye] = useState(false);
  return (
    <Page titre={oubli.titre} classe="page-etroite">
      {envoye ? (
        <p className="information" role="status">
          {oubli.envoye}
        </p>
      ) : (
        <FormulaireOubli envoye={() => setEnvoye(true)} />
      )}
      <p className="lien-bas">
        <Link to="/connexion">{oubli.retour}</Link>
      </p>
    </Page>
  );
}

function FormulaireOubli({ envoye }: { envoye: () => void }) {
  const etat = useFormulaire(schema, async (valeurs) => {
    await demanderReinitialisation(valeurs.email);
    envoye();
  });
  return (
    <Formulaire etat={etat} envoi={oubli.envoyer}>
      <Champ nom="email" type="email" etiquette={oubli.email} autoComplete="username" />
    </Formulaire>
  );
}
