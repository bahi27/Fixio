package fr.bahi27.application.rgpd;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import java.time.Instant;
import java.util.List;

/** Missions d'un participant qui supprime son compte : aucune ne doit etre en cours. */
public class NettoyageMissions {

  public static final String MISSION_EN_COURS =
      "Terminez ou annulez vos missions planifiees ou en cours avant de supprimer votre compte";

  private final MissionRepository missionRepository;

  public NettoyageMissions(MissionRepository missionRepository) {
    this.missionRepository = missionRepository;
  }

  /** A appeler avant toute ecriture : refuse si une mission est planifiee ou en cours. */
  public List<Mission> verifierAucuneEnCours(Long utilisateurId) {
    List<Mission> missions =
        Pages.toutes(page -> missionRepository.trouverParUtilisateur(utilisateurId, null, page));
    boolean enCours =
        missions.stream()
            .anyMatch(
                m ->
                    m.getStatut() == StatutMission.PLANIFIEE
                        || m.getStatut() == StatutMission.EN_COURS);
    if (enCours) {
      throw new RegleMetierException(MISSION_EN_COURS);
    }
    return missions;
  }

  public void anonymiser(List<Mission> missions, Instant maintenant) {
    for (Mission mission : missions) {
      mission.anonymiserAdresse(maintenant);
      missionRepository.sauvegarder(mission);
    }
  }
}
