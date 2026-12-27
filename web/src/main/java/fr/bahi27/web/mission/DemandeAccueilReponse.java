package fr.bahi27.web.mission;

import fr.bahi27.application.mission.LigneDemande;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;
import java.util.List;

/**
 * Une demande du client sur son accueil.
 *
 * @param prixMinCentimes plus petit prix des offres en attente, null sans offre
 * @param artisansEnAttente auteurs des offres en attente : nom d'affichage seulement
 * @param mission null tant qu'aucune offre n'est acceptee
 */
public record DemandeAccueilReponse(
    Long id,
    Long specialiteId,
    String precisionMetier,
    String titre,
    StatutDemande statut,
    Instant creeLe,
    int offresEnAttente,
    Long prixMinCentimes,
    List<ArtisanAccueilReponse> artisansEnAttente,
    MissionAccueil mission) {

  /** La mission nee de la demande, avec le nom de l'artisan choisi. */
  public record MissionAccueil(
      Long id, StatutMission statut, Instant datePlanifiee, String artisanNomAffichage) {}

  public static DemandeAccueilReponse depuis(LigneDemande ligne) {
    Demande demande = ligne.demande();
    return new DemandeAccueilReponse(
        demande.getId(),
        demande.getSpecialiteId(),
        demande.getPrecisionMetier(),
        demande.getTitre(),
        demande.getStatut(),
        demande.getCreeLe(),
        ligne.offresEnAttente().size(),
        ligne.offresEnAttente().stream()
            .map(Offre::getPrixProposeCentimes)
            .min(Long::compare)
            .orElse(null),
        ligne.artisansEnAttente().stream().map(ArtisanAccueilReponse::depuis).toList(),
        mission(ligne));
  }

  private static MissionAccueil mission(LigneDemande ligne) {
    if (ligne.mission() == null) {
      return null;
    }
    return new MissionAccueil(
        ligne.mission().getId(),
        ligne.mission().getStatut(),
        ligne.mission().getDatePlanifiee(),
        ligne.artisanRetenu() == null ? null : ligne.artisanRetenu().getNomAffichage());
  }
}
