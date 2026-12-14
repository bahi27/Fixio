package fr.bahi27.application.mission;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.request.Attribution;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;

/**
 * Retrouve une mission pour l'un de ses participants. Mission absente ou d'autrui : meme 404, son
 * existence n'est pas revelee. Sert aux avis, aux messages et aux notifications.
 */
public class ParticipationMission {

  private final MissionRepository missionRepository;
  private final AttributionService attributionService;
  private final ProfilArtisanService profilArtisanService;

  public ParticipationMission(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.profilArtisanService = profilArtisanService;
  }

  public Participation duClient(Long clientId, Long missionId) {
    Participation participation = lire(missionId, true);
    if (!participation.clientId().equals(clientId)) {
      throw introuvable();
    }
    return participation;
  }

  public Participation deLArtisan(Long utilisateurId, Long missionId) {
    Participation participation = lire(missionId, false);
    if (!participation.artisanUtilisateurId().equals(utilisateurId)) {
      throw introuvable();
    }
    return participation;
  }

  /** Participants d'une mission, sans controle d'acces : usage interne (notifications). */
  public Participation participants(Long missionId) {
    return lire(missionId, false);
  }

  private Participation lire(Long missionId, boolean estClient) {
    Mission mission =
        missionRepository.trouverParId(missionId).orElseThrow(ParticipationMission::introuvable);
    Attribution attribution = attributionService.consulter(mission.getOffreId());
    Long artisan = profilArtisanService.consulterRetenu(attribution.artisanId()).utilisateurId();
    return new Participation(
        mission, attribution.clientId(), artisan, attribution.artisanId(), estClient);
  }

  private static RessourceIntrouvableException introuvable() {
    return new RessourceIntrouvableException("Mission introuvable");
  }
}
