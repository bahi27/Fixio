package fr.bahi27.application.request;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;

/**
 * Porte d'entree du module mission vers une demande attribuee. L'appelant a deja verifie les droits
 * et ouvert la transaction.
 */
public class AttributionService {

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;

  public AttributionService(DemandeRepository demandeRepository, OffreRepository offreRepository) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
  }

  public Attribution consulter(Long offreId) {
    Offre offre =
        offreRepository
            .trouverParId(offreId)
            .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable"));
    Demande demande = trouverDemande(offre.getDemandeId());
    return new Attribution(
        offreId, demande.getId(), demande.getClientId(), offre.getArtisanId(), demande.getTitre());
  }

  public void terminerDemande(Long demandeId, Instant maintenant) {
    Demande demande = trouverDemande(demandeId);
    demande.terminer(maintenant);
    demandeRepository.sauvegarder(demande);
  }

  /** L'offre reste ACCEPTEE : elle garde la trace de l'artisan qui avait ete retenu. */
  public void annulerDemande(Long demandeId, Instant maintenant) {
    Demande demande = trouverDemande(demandeId);
    demande.annulerAttribution(maintenant);
    demandeRepository.sauvegarder(demande);
  }

  private Demande trouverDemande(Long demandeId) {
    return demandeRepository
        .trouverParId(demandeId)
        .orElseThrow(() -> new RessourceIntrouvableException("Demande introuvable"));
  }
}
