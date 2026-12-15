import { useQuery } from '@tanstack/react-query';
import { cheminPhotosArtisan, lireDemandeDisponible } from '../api/artisan';
import type {
  DemandeArtisan as Demande,
  DemandeArtisanDetail as Detail,
  Photo,
} from '../api/schemas';
import { Besoin } from '../composants/Besoin';
import { Donnees } from '../composants/Donnees';
import { LienPrincipal } from '../composants/LienPrincipal';
import { nomMetier, useMetiers } from '../composants/metiers';
import { CorpsDetail, PageDetail } from '../composants/PageDetail';
import { useIdentifiant } from '../composants/parametres';
import { Photos } from '../composants/Photos';
import { PropositionOffre } from '../composants/PropositionOffre';
import { pageDecrite } from '../composants/sections';
import { sectionHistorique, sectionResume } from '../composants/sectionsCommunes';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { demandes: t, detail: titres, suite, missions } = textes;

export function DemandeArtisan() {
  const id = useIdentifiant();
  const requete = useQuery({
    queryKey: ['demande-disponible', id],
    queryFn: () => lireDemandeDisponible(id),
  });
  const demande = requete.data?.demande;
  return (
    <PageDetail
      titre={demande ? t.titreDetail(demande.titre) : t.detail}
      parents={[pageDecrite('/artisan/demandes')]}
      statut={demande?.statut}
    >
      <Donnees requete={requete}>{(detail) => <Contenu detail={detail} />}</Donnees>
    </PageDetail>
  );
}

/** L'artisan ne voit ni le budget ni l'adresse : le métier, la date, la ville. */
function Contenu({ detail: { demande, piecesJointes } }: { detail: Detail }) {
  const metiers = useMetiers();
  return (
    <CorpsDetail
      reperes={[
        [t.metier, nomMetier(metiers.data, demande.specialiteId)],
        [t.dateSouhaitee, formaterDate(demande.dateInterventionSouhaitee)],
        [t.lieu, demande.ville],
      ]}
      etape={etapeArtisan(demande)}
      action={<ActionPrincipale demande={demande} />}
      sections={sections(demande, piecesJointes)}
    />
  );
}

const sections = (demande: Demande, photos: Photo[]) => [
  sectionResume(<Besoin demande={demande} />),
  {
    id: 'photos',
    titre: titres.photos,
    contenu: <Photos photos={photos} chemin={cheminPhotosArtisan(demande.id)} />,
  },
  sectionHistorique([{ date: demande.creeLe, quoi: t.creee, qui: missions.client }]),
];

function etapeArtisan({ statut }: Demande): string {
  if (statut === 'PUBLIEE') return suite.demande.proposer;
  return statut === 'ATTRIBUEE' ? suite.demande.retenue : suite.demande.fermee;
}

function ActionPrincipale({ demande: { id, statut } }: { demande: Demande }) {
  if (statut === 'PUBLIEE') return <PropositionOffre demandeId={id} />;
  return <LienPrincipal vers="/artisan/missions" texte={t.voirMissions} />;
}
