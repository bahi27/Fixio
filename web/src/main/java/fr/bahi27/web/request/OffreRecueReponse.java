package fr.bahi27.web.request;

import fr.bahi27.application.catalog.ArtisanPublic;
import fr.bahi27.application.request.OffreRecue;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Instant;
import java.util.Set;

/** Offre vue par le client ; l'artisan n'y apparait que par ses champs publics. */
public record OffreRecueReponse(
    Long id,
    Long prixProposeCentimes,
    String description,
    Double dureeEstimeeHeures,
    Instant dateExpiration,
    StatutOffre statut,
    Instant creeLe,
    ArtisanOffreReponse artisan) {

  /** Un test verrouille cette liste : ni SIRET, ni email, ni telephone, ni nom legal. */
  public record ArtisanOffreReponse(
      String nomAffichage,
      double noteMoyenne,
      int nombreAvis,
      Long tarifHoraireIndicatifCentimes,
      String villeIntervention,
      Set<MoyenPaiement> moyensPaiement,
      String photo) {}

  public static OffreRecueReponse depuis(OffreRecue recue, String photo) {
    Offre offre = recue.offre();
    return new OffreRecueReponse(
        offre.getId(),
        offre.getPrixProposeCentimes(),
        offre.getDescription(),
        offre.getDureeEstimeeHeures(),
        offre.getDateExpiration(),
        offre.getStatut(),
        offre.getCreeLe(),
        artisan(recue.artisan(), photo));
  }

  private static ArtisanOffreReponse artisan(ArtisanPublic artisan, String photo) {
    if (artisan == null) {
      return null;
    }
    return new ArtisanOffreReponse(
        artisan.nomAffichage(),
        artisan.noteMoyenne(),
        artisan.nombreAvis(),
        artisan.tarifHoraireIndicatifCentimes(),
        artisan.villeIntervention(),
        artisan.moyensPaiement(),
        photo);
  }
}
