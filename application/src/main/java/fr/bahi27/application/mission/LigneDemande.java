package fr.bahi27.application.mission;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Une demande du client et ce qui en est ne.
 *
 * @param artisansEnAttente auteurs des offres en attente, dans l'ordre des offres
 * @param mission null tant qu'aucune offre n'est acceptee
 * @param artisanRetenu null tant qu'aucune offre n'est acceptee
 */
public record LigneDemande(
    Demande demande,
    List<Offre> offresEnAttente,
    List<ProfilArtisan> artisansEnAttente,
    Mission mission,
    ProfilArtisan artisanRetenu) {

  public LigneDemande {
    offresEnAttente = List.copyOf(offresEnAttente);
    artisansEnAttente = List.copyOf(artisansEnAttente);
  }

  static LigneDemande depuis(
      Demande demande,
      List<Offre> offres,
      List<Mission> missions,
      Map<Long, ProfilArtisan> artisans) {
    List<Offre> siennes =
        offres.stream().filter(o -> o.getDemandeId().equals(demande.getId())).toList();
    List<Offre> enAttente = siennes.stream().filter(Offre::estEnAttente).toList();
    List<ProfilArtisan> auteurs =
        enAttente.stream()
            .map(o -> artisans.get(o.getArtisanId()))
            .filter(Objects::nonNull)
            .toList();
    Optional<Offre> acceptee =
        siennes.stream().filter(o -> o.getStatut() == StatutOffre.ACCEPTEE).findFirst();
    return new LigneDemande(
        demande,
        enAttente,
        auteurs,
        acceptee.flatMap(o -> missionDe(o, missions)).orElse(null),
        acceptee.map(o -> artisans.get(o.getArtisanId())).orElse(null));
  }

  private static Optional<Mission> missionDe(Offre acceptee, List<Mission> missions) {
    return missions.stream().filter(m -> m.getOffreId().equals(acceptee.getId())).findFirst();
  }
}
