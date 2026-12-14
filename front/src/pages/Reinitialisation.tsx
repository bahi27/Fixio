import { Link, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { reinitialiserMotDePasse } from '../api/compte';
import { useAnnoncer } from '../composants/annonce';
import { ChampMotDePasse } from '../composants/Champ';
import { Formulaire } from '../composants/Formulaire';
import { Page } from '../composants/Page';
import { useFormulaire } from '../composants/useFormulaire';
import { nouveauMotDePasse } from '../regles';
import { textes } from '../textes';
import { useJetonDuLien } from './jetonDuLien';

const { reinitialisation: t } = textes;

const schema = z.object({ motDePasse: nouveauMotDePasse });

export function Reinitialisation() {
  const jeton = useJetonDuLien();
  return (
    <Page titre={t.titre} classe="page-etroite">
      {jeton ? <FormulaireReinitialisation jeton={jeton} /> : <LienAbsent />}
    </Page>
  );
}

function FormulaireReinitialisation({ jeton }: { jeton: string }) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schema, async ({ motDePasse }) => {
    await reinitialiserMotDePasse(jeton, motDePasse);
    annoncer(t.fait, { chemin: '/connexion' });
    await naviguer('/connexion', { replace: true });
  });
  return (
    <Formulaire etat={etat} envoi={t.envoyer}>
      <ChampMotDePasse
        nom="motDePasse"
        etiquette={t.motDePasse}
        aide={textes.inscription.motDePasseAide}
        autoComplete="new-password"
      />
    </Formulaire>
  );
}

function LienAbsent() {
  return (
    <>
      <p className="information">{t.lienAbsent}</p>
      <p className="lien-bas">
        <Link to="/mot-de-passe-oublie">{t.nouveauLien}</Link>
      </p>
    </>
  );
}
