package fr.bahi27.web.request;

import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Instant;

/** Offre vue par l'ADMIN : identifiants de la demande et du profil artisan, sans coordonnees. */
public record OffreAdminReponse(
    Long id,
    Long demandeId,
    Long artisanId,
    Long prixProposeCentimes,
    String description,
    Double dureeEstimeeHeures,
    Instant dateExpiration,
    StatutOffre statut,
    Instant creeLe) {

  public static OffreAdminReponse depuis(Offre offre) {
    return new OffreAdminReponse(
        offre.getId(),
        offre.getDemandeId(),
        offre.getArtisanId(),
        offre.getPrixProposeCentimes(),
        offre.getDescription(),
        offre.getDureeEstimeeHeures(),
        offre.getDateExpiration(),
        offre.getStatut(),
        offre.getCreeLe());
  }
}
