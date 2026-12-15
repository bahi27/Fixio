import { useQuery } from '@tanstack/react-query';
import { lireAvisAdmin, masquerAvis } from '../api/echanges';
import type { AvisAdmin } from '../api/schemas';
import { ActionConfirmee } from '../composants/Action';
import { Details } from '../composants/Details';
import { Liste } from '../composants/Liste';
import { Etoiles } from '../composants/Note';
import { PageDeSection } from '../composants/PageDeSection';
import { usePage } from '../composants/parametres';
import { formaterDateHeure } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { avisAdmin: t } = textes;

/** Tous les avis, masqués compris ; masquer retire l'avis de la note de l'artisan. */
export function AdminAvis() {
  const page = usePage();
  const requete = useQuery({ queryKey: ['avis-admin', page], queryFn: () => lireAvisAdmin(page) });
  return (
    <PageDeSection>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(avis) => <FicheAvis avis={avis} />}
      </Liste>
    </PageDeSection>
  );
}

function FicheAvis({ avis }: { avis: AvisAdmin }) {
  return (
    <article className="offre">
      <h2>{t.numero(avis.id)}</h2>
      <Etoiles note={avis.note} />
      {avis.commentaire && <p className="texte-libre">{avis.commentaire}</p>}
      <Details
        lignes={[
          [t.mission, String(avis.missionId)],
          [t.profil, String(avis.profilArtisanId)],
          [t.date, formaterDateHeure(avis.creeLe)],
        ]}
      />
      <Moderation avis={avis} />
    </article>
  );
}

function Moderation({ avis }: { avis: AvisAdmin }) {
  if (avis.masque) return <p className="information">{t.masque}</p>;
  return (
    <ActionConfirmee
      libelle={t.masquer}
      nomComplet={t.masquerNom(avis.id)}
      apparence="danger"
      titre={t.masquerTitre}
      texte={t.masquerTexte}
      action={() => masquerAvis(avis.id)}
      reussite={t.masqueOk}
    />
  );
}
