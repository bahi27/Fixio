import { useNavigate } from 'react-router-dom';
import { accepterOffre } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { formaterPrix } from '../format';
import { textes } from '../textes';
import { ActionConfirmee } from './Action';
import type { Apparence } from './Bouton';
import { useAnnoncer } from './annonce';

const { offresRecues: t } = textes;

export const nomArtisan = (offre?: OffreRecue) => offre?.artisan?.nomAffichage ?? t.artisan;

interface Proprietes {
  offre: OffreRecue;
  demandeId: number;
  apparence?: Apparence;
}

/** Accepter une offre, après confirmation : les autres sont refusées, la mission est créée. */
export function ChoisirOffre({ offre, demandeId, apparence }: Proprietes) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const artisan = nomArtisan(offre);
  const accepter = async () => {
    const { missionId } = await accepterOffre(demandeId, offre.id);
    annoncer(t.acceptee, { chemin: `/missions/${missionId}` });
    await naviguer(`/missions/${missionId}`);
  };
  return (
    <ActionConfirmee
      libelle={t.choisir(artisan)}
      titre={t.confirmationTitre}
      texte={t.confirmation(artisan, formaterPrix(offre.prixProposeCentimes))}
      apparence={apparence}
      action={accepter}
    />
  );
}
