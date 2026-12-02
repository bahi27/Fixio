package fr.bahi27.persistence.request;

import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class OffreMapper {

  private OffreMapper() {}

  static Offre versDomaine(OffreEntity entity) {
    return new Offre(
        entity.getId(),
        entity.getDemandeId(),
        entity.getArtisanId(),
        entity.getPrixProposeCentimes(),
        entity.getDescription(),
        entity.getDureeEstimeeHeures(),
        entity.getDateExpiration(),
        StatutOffre.valueOf(entity.getStatut()),
        entity.getCreeLe(),
        entity.getModifieLe());
  }

  static OffreEntity versEntite(Offre offre) {
    return new OffreEntity(
        offre.getId(),
        offre.getDemandeId(),
        offre.getArtisanId(),
        offre.getPrixProposeCentimes(),
        offre.getDescription(),
        offre.getDureeEstimeeHeures(),
        offre.getDateExpiration(),
        offre.getStatut().name(),
        offre.getCreeLe(),
        offre.getModifieLe());
  }
}
