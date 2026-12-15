import { lireMesOffres } from '../api/artisan';
import type { DemandeArtisan, OffreArtisan } from '../api/schemas';
import { Annonce } from '../composants/Annonce';
import {
  VignetteArtisan,
  demandeLisible,
  useDemandeDisponible,
} from '../composants/CartesDemandes';
import type { NomIcone } from '../composants/Icone';
import { ListeParStatut } from '../composants/ListeParStatut';
import { iconeMetier, useMetiers } from '../composants/metiers';
import { Statut } from '../composants/Statut';
import { LienVers } from '../composants/SuiteListeVide';
import { formaterDateCourte, formaterPrixCourt } from '../format';
import { textes } from '../textes';

const { artisan: t, offresRecues } = textes;
const STATUTS = ['EN_ATTENTE', 'ACCEPTEE', 'REFUSEE', 'RETIREE', 'EXPIREE'] as const;

export function MesOffres() {
  return (
    <ListeParStatut
      cle="mes-offres"
      chemin="/artisan/offres"
      lire={lireMesOffres}
      choix={STATUTS}
      vide={t.offresVide}
      siVide={<LienVers chemin="/artisan/demandes" texte={t.voirDemandes} />}
    >
      {(offre) => <Offre offre={offre} />}
    </ListeParStatut>
  );
}

/** La liste ne donne que le numéro de la demande : son détail donne le titre, la ville, la photo. */
function Offre({ offre }: { offre: OffreArtisan }) {
  const demande = useDemandeDisponible(offre.demandeId, demandeLisible(offre)).data?.demande;
  const icone = iconeMetier(useMetiers().data, demande?.specialiteId ?? 0);
  return (
    <Annonce
      titre={demande?.titre ?? t.demandeNumero(offre.demandeId)}
      lien={`/artisan/offres/${offre.id}`}
      vignette={<VignetteArtisan demandeId={offre.demandeId} icone={icone} />}
      pastille={<Statut valeur={offre.statut} />}
      prix={formaterPrixCourt(offre.prixProposeCentimes)}
      infos={infos(offre, demande)}
    />
  );
}

function infos(offre: OffreArtisan, demande?: DemandeArtisan): [NomIcone, string][] {
  const valable: [NomIcone, string] = [
    'horloge',
    offresRecues.valableJusquau(formaterDateCourte(offre.dateExpiration)),
  ];
  return demande ? [['lieu', demande.ville], valable] : [valable];
}
