package fr.bahi27.web.request;

import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Instant;

/** Offre vue par son auteur ; la demande n'est designee que par son identifiant. */
public record OffreArtisanReponse(
    Long id,
    Long demandeId,
    Long prixProposeCentimes,
    String description,
    Double dureeEstimeeHeures,
    Instant dateExpiration,
    StatutOffre statut,
    Instant creeLe,
    Instant modifieLe) {

  public static OffreArtisanReponse depuis(Offre offre) {
    return new OffreArtisanReponse(
        offre.getId(),
        offre.getDemandeId(),
        offre.getPrixProposeCentimes(),
        offre.getDescription(),
        offre.getDureeEstimeeHeures(),
        offre.getDateExpiration(),
        offre.getStatut(),
        offre.getCreeLe(),
        offre.getModifieLe());
  }
}
