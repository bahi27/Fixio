import { useQuery } from '@tanstack/react-query';
import { cheminPhotosArtisan, lireDemandeDisponible } from '../api/artisan';
import { cheminPhotos, lirePhotos } from '../api/demandes';
import type { Demande, DemandeArtisan, OffreArtisan } from '../api/schemas';
import { formaterDateCourte, formaterBudget } from '../format';
import { textes } from '../textes';
import { Annonce, Pastille, Vignette } from './Annonce';
import type { NomIcone } from './Icone';
import { iconeMetier, nomMetier, useMetiers } from './metiers';
import { Statut } from './Statut';
import { useVisible } from './useVisible';

/**
 * Les photos d'une demande changent rarement : une carte ne les redemande pas de la session. Chaque
 * requête compte dans la limite de débit du serveur. La page de la demande, elle, relit toujours.
 */
const TOUJOURS = Infinity;

interface Carte<T> {
  demande: T;
  niveau?: 2 | 3;
}

export function CarteDemandeClient({ demande, niveau }: Carte<Demande>) {
  const icone = iconeMetier(useMetiers().data, demande.specialiteId);
  const { id, budgetMinCentimes, budgetMaxCentimes } = demande;
  return (
    <Annonce
      titre={demande.titre}
      lien={`/demandes/${id}`}
      niveau={niveau}
      vignette={<VignetteClient demandeId={id} icone={icone} />}
      pastille={<Statut valeur={demande.statut} />}
      prix={formaterBudget(budgetMinCentimes, budgetMaxCentimes, textes.demandes.sansBudget)}
      infos={[['lieu', demande.ville], quand(demande)]}
    />
  );
}

/** L'artisan ne voit pas le budget : la carte montre le métier à la place du prix. */
export function CarteDemandeArtisan({ demande, niveau }: Carte<DemandeArtisan>) {
  const metiers = useMetiers().data;
  const { id, specialiteId, precisionMetier } = demande;
  return (
    <Annonce
      titre={demande.titre}
      lien={`/artisan/demandes/${id}`}
      niveau={niveau}
      vignette={<VignetteArtisan demandeId={id} icone={iconeMetier(metiers, specialiteId)} />}
      pastille={<Urgence demande={demande} />}
      prix={nomMetier(metiers, specialiteId, precisionMetier)}
      infos={[['lieu', `${demande.codePostal} ${demande.ville}`], quand(demande)]}
    />
  );
}

const quand = (demande: Demande | DemandeArtisan): [NomIcone, string] => [
  'calendrier',
  textes.demandes.pourLe(formaterDateCourte(demande.dateInterventionSouhaitee)),
];

function Urgence({ demande }: { demande: DemandeArtisan }) {
  if (demande.urgence !== 'URGENTE') return null;
  return <Pastille ton="attente">{textes.urgences.URGENTE}</Pastille>;
}

interface Source {
  demandeId: number;
  icone: NomIcone;
}

function VignetteClient({ demandeId, icone }: Source) {
  const [cible, visible] = useVisible<HTMLDivElement>();
  const photos = useQuery({
    queryKey: ['photos', demandeId],
    queryFn: () => lirePhotos(demandeId),
    enabled: visible,
    staleTime: TOUJOURS,
  });
  const premiere = photos.data?.[0];
  const photo = premiere && `${cheminPhotos(demandeId)}/${premiere.id}/contenu`;
  return <Vignette cible={cible} icone={icone} photo={photo} />;
}

/** Le détail lu ici est celui de la page de la demande : l'ouvrir ensuite ne coûte rien de plus. */
export function VignetteArtisan({ demandeId, icone }: Source) {
  const [cible, visible] = useVisible<HTMLDivElement>();
  const detail = useDemandeDisponible(demandeId, visible);
  const premiere = detail.data?.piecesJointes[0];
  const photo = premiere && `${cheminPhotosArtisan(demandeId)}/${premiere.id}/contenu`;
  return <Vignette cible={cible} icone={icone} photo={photo} />;
}

/** L'artisan garde l'accès à la demande tant que son offre est en attente ou retenue. */
export const demandeLisible = ({ statut }: OffreArtisan) =>
  statut === 'EN_ATTENTE' || statut === 'ACCEPTEE';

export function useDemandeDisponible(demandeId: number, active: boolean) {
  return useQuery({
    queryKey: ['demande-disponible', demandeId],
    queryFn: () => lireDemandeDisponible(demandeId),
    enabled: active,
    staleTime: TOUJOURS,
    retry: false,
  });
}
