import { useState } from 'react';
import { z } from 'zod';
import { ecrireMessage } from '../api/echanges';
import type { Cote } from '../api/echanges';
import { texte } from '../regles';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { useFormulaire } from './useFormulaire';

const { conversation: t } = textes;
/** Le champ ne s'appelle pas « contenu » : c'est déjà l'identifiant de la zone principale. */
const schemaMessage = z.object({ message: texte(1000) });

interface Proprietes {
  cote: Cote;
  missionId: number;
  autre: string;
}

/**
 * Une ligne et un bouton, comme une messagerie : pas de mention « obligatoire », un message vide
 * n'est simplement pas envoyé. Après l'envoi, le champ repart vide.
 */
export function EcritureMessage({ cote, missionId, autre }: Proprietes) {
  const [envois, setEnvois] = useState(0);
  const etat = useFormulaire(schemaMessage, async ({ message }) => {
    await ecrireMessage(cote, missionId, message);
    setEnvois((nombre) => nombre + 1);
  });
  const erreur = etat.erreurs.message ?? etat.generale;
  return (
    <form key={envois} noValidate className="conversation-ecriture" onSubmit={etat.soumettre}>
      <ChampMessage autre={autre} erreur={erreur} />
      <Bouton type="submit" apparence="secondaire" enCours={etat.enCours}>
        {etat.enCours ? textes.commun.enCours : t.envoyer}
      </Bouton>
      <span id="message-aide" className="visuellement-cache">
        {t.aide}
      </span>
      {erreur && <Erreur texte={erreur} />}
    </form>
  );
}

const Erreur = ({ texte: contenu }: { texte: string }) => (
  <p id="message-erreur" role="alert" className="erreur-champ avec-erreur">
    {contenu}
  </p>
);

function ChampMessage({ autre, erreur }: { autre: string; erreur: string | null }) {
  return (
    <>
      <label htmlFor="message" className="visuellement-cache">
        {t.ecrireA(autre)}
      </label>
      <textarea
        id="message"
        name="message"
        rows={1}
        maxLength={1000}
        placeholder={t.ecrireA(autre)}
        aria-invalid={erreur ? true : undefined}
        aria-describedby={erreur ? 'message-aide message-erreur' : 'message-aide'}
      />
    </>
  );
}
