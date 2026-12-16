import { useQuery } from '@tanstack/react-query';
import { cheminPhotosArtisan, lireDemandeDisponible } from '../api/artisan';
import type { DemandeArtisanDetail as Detail } from '../api/schemas';
import { BoiteEtape } from '../composants/BoiteEtape';
import { Donnees } from '../composants/Donnees';
import { useMetiers } from '../composants/metiers';
import { PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { Photos } from '../composants/Photos';
import { DEMANDE_ARTISAN } from '../composants/prochaineEtape';
import { PropositionOffre } from '../composants/PropositionOffre';
import { resumeDemande, sousTitreDemande } from '../composants/resumeDemande';
import { HistoriqueSimple, ResumeDetail, SectionDetail } from '../composants/SectionDetail';
import { pageDecrite } from '../composants/sections';
import { textes } from '../textes';

const { demandes: t, detail: titres, missions } = textes;

export function DemandeArtisan() {
  const id = useIdentifiant();
  const metiers = useMetiers().data;
  const requete = useQuery({
    queryKey: ['demande-disponible', id],
    queryFn: () => lireDemandeDisponible(id),
  });
  const demande = requete.data?.demande;
  return (
    <PageDetail
      retour={pageDecrite('/artisan/demandes')}
      titre={demande?.titre ?? t.detail}
      sousTitre={demande ? sousTitreDemande(demande, metiers) : []}
      statut={demande?.statut}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** L'artisan ne voit ni le budget ni l'adresse : le métier, la date, la ville. */
function Contenu({ detail: { demande, piecesJointes } }: { detail: Detail }) {
  const metiers = useMetiers().data;
  return (
    <>
      <BoiteEtape etape={DEMANDE_ARTISAN[demande.statut]}>
        {() => <PropositionOffre demandeId={demande.id} />}
      </BoiteEtape>
      <ResumeDetail lignes={resumeDemande(demande, metiers)} />
      <SectionDetail id="description" titre={titres.description}>
        <p className="texte-libre">{demande.description}</p>
        <Photos photos={piecesJointes} chemin={cheminPhotosArtisan(demande.id)} />
      </SectionDetail>
      <HistoriqueSimple
        evenements={[{ date: demande.creeLe, quoi: t.creee, qui: missions.client }]}
      />
    </>
  );
}
