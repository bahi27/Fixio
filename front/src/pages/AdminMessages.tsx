import { useQuery } from '@tanstack/react-query';
import { lireMessagesSignales, modererMessage } from '../api/echanges';
import type { MessageSignale } from '../api/schemas';
import { Action, ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { usePage } from '../composants/parametres';
import { formaterDateHeure } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { messagesAdmin: t } = textes;

/** Messages signalés en attente : les masquer, ou classer le signalement sans suite. */
export function AdminMessages() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['messages-signales', page],
    queryFn: () => lireMessagesSignales(page),
  });
  return (
    <PageDeSection>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(message) => <FicheMessage message={message} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheMessage({ message }: { message: MessageSignale }) {
  return (
    <article className="offre">
      <h2>{t.numero(message.id)}</h2>
      <p className="texte-libre">{message.contenu}</p>
      <Details
        lignes={[
          [t.mission, String(message.missionId)],
          [t.auteur, String(message.auteurId)],
          [t.ecrit, formaterDateHeure(message.creeLe)],
          [t.signale, message.signaleLe ? formaterDateHeure(message.signaleLe) : '-'],
        ]}
      />
      <Decision id={message.id} />
    </article>
  );
}

function Decision({ id }: { id: number }) {
  return (
    <div className="actions">
      <Masquage id={id} />
      <Action
        libelle={t.classer}
        nomComplet={t.classerNom(id)}
        apparence="secondaire"
        action={() => modererMessage(id, 'classer')}
        reussite={t.classeOk}
      />
    </div>
  );
}

function Masquage({ id }: { id: number }) {
  return (
    <ActionConfirmee
      libelle={t.masquer}
      nomComplet={t.masquerNom(id)}
      apparence="danger"
      titre={t.masquerTitre}
      texte={t.masquerTexte}
      action={() => modererMessage(id, 'masquer')}
      reussite={t.masqueOk}
    />
  );
}
