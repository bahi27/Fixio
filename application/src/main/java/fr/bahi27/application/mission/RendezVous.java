package fr.bahi27.application.mission;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Une intervention planifiee. Seulement le titre et la ville : les coordonnees restent dans le
 * detail de la mission.
 */
public record RendezVous(
    Mission mission, String titreDemande, String ville, ProfilArtisan artisan) {

  static final Comparator<RendezVous> PLUS_PROCHE_D_ABORD =
      Comparator.comparing(
          (RendezVous r) -> r.mission().getDatePlanifiee(), AccueilService.datesNullesALaFin());

  static RendezVous depuis(
      Mission mission,
      List<Offre> offres,
      Map<Long, Demande> demandes,
      Map<Long, ProfilArtisan> artisans) {
    Offre offre =
        offres.stream()
            .filter(o -> o.getId().equals(mission.getOffreId()))
            .findFirst()
            .orElseThrow();
    Demande demande = demandes.get(offre.getDemandeId());
    return new RendezVous(
        mission, demande.getTitre(), demande.getVille(), artisans.get(offre.getArtisanId()));
  }
}
