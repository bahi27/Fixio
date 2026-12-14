import { useMutation } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { confirmerEmail } from '../api/compte';
import { messageDe } from '../api/erreurs';
import { Bouton } from '../composants/Bouton';
import { Page } from '../composants/Page';
import { textes } from '../textes';
import { useJetonDuLien } from './jetonDuLien';

const { confirmation: t } = textes;

/** Un clic est demandé : un robot qui ouvre le lien ne confirme rien à la place de la personne. */
export function ConfirmationEmail() {
  const jeton = useJetonDuLien();
  return (
    <Page titre={t.titre} classe="page-etroite">
      {jeton ? <Confirmer jeton={jeton} /> : <p className="information">{t.lienAbsent}</p>}
    </Page>
  );
}

function Confirmer({ jeton }: { jeton: string }) {
  const envoi = useMutation({ mutationFn: () => confirmerEmail(jeton) });
  if (envoi.isSuccess) return <Confirmee />;
  return (
    <>
      <p>{t.aide}</p>
      {envoi.isError && <p role="alert">{messageDe(envoi.error)}</p>}
      <Bouton enCours={envoi.isPending} onClick={() => envoi.mutate()}>
        {t.envoyer}
      </Bouton>
    </>
  );
}

function Confirmee() {
  return (
    <>
      <p className="information" role="status">
        {t.fait}
      </p>
      <p className="lien-bas">
        <Link to="/">{t.continuer}</Link>
      </p>
    </>
  );
}
