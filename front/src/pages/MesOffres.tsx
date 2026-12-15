import { lireMesOffres, retirerOffre } from '../api/artisan';
import type { DemandeArtisan, OffreArtisan } from '../api/schemas';
import type { NomIcone } from '../composants/Icone';
import { ActionConfirmee } from '../composants/Action';
import { Annonce } from '../composants/Annonce';
import { VignetteArtisan, useDemandeDisponible } from '../composants/CartesDemandes';
import { Liste } from '../composants/Liste';
import { iconeMetier, useMetiers } from '../composants/metiers';
import { PageDeSection } from '../composants/PageDeSection';
import { Statut } from '../composants/Statut';
import { formaterDateCourte, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { useListePaginee } from '../composants/listePaginee';
import { LienVers } from '../composants/SuiteListeVide';

const { artisan: t, offresRecues } = textes;

export function MesOffres() {
  const requete = useListePaginee(['mes-offres'], lireMesOffres);
  return (
    <PageDeSection>
      <Liste
        requete={requete}
        vide={t.offresVide}
        siVide={<LienVers chemin="/artisan/demandes" texte={t.voirDemandes} />}
        grille
      >
        {(offre) => <Offre offre={offre} />}
      </Liste>
    </PageDeSection>
  );
}

/**
 * La liste des offres ne donne que le numéro de la demande. Tant que l'artisan y a accès (offre en
 * attente ou retenue), le détail de la demande donne son titre, sa ville et sa photo.
 */
function Offre({ offre }: { offre: OffreArtisan }) {
  const enAttente = offre.statut === 'EN_ATTENTE';
  const lisible = enAttente || offre.statut === 'ACCEPTEE';
  const demande = useDemandeDisponible(offre.demandeId, lisible).data?.demande;
  const icone = iconeMetier(useMetiers().data, demande?.specialiteId ?? 0);
  return (
    <Annonce
      titre={demande?.titre ?? t.demandeNumero(offre.demandeId)}
      lien={enAttente ? `/artisan/demandes/${offre.demandeId}` : undefined}
      vignette={<VignetteArtisan demandeId={offre.demandeId} icone={icone} />}
      pastille={<Statut valeur={offre.statut} />}
      prix={formaterPrixCourt(offre.prixProposeCentimes)}
      infos={infos(offre, demande)}
    >
      {enAttente && <Retrait offre={offre} />}
    </Annonce>
  );
}

function infos(offre: OffreArtisan, demande?: DemandeArtisan): [NomIcone, string][] {
  const valable: [NomIcone, string] = [
    'horloge',
    offresRecues.valableJusquau(formaterDateCourte(offre.dateExpiration)),
  ];
  return demande ? [['lieu', demande.ville], valable] : [valable];
}

function Retrait({ offre }: { offre: OffreArtisan }) {
  return (
    <div className="annonce-actions">
      <ActionConfirmee
        libelle={t.retirer}
        nomComplet={t.retirerOffre(offre.demandeId)}
        titre={t.retirerTitre}
        texte={t.retirerConfirmation}
        apparence="danger"
        large
        action={() => retirerOffre(offre.id)}
        reussite={t.retiree}
      />
    </div>
  );
}
