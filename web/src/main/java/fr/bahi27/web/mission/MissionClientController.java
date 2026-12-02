package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionClientService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Missions du client connecte : role CLIENT, celles de ses demandes seulement. */
@RestController
@RequestMapping("/api/clients/moi/missions")
public class MissionClientController {

  private final MissionClientService missionClientService;

  public MissionClientController(MissionClientService missionClientService) {
    this.missionClientService = missionClientService;
  }

  @PostMapping("/{missionId}/annulation")
  public MissionReponse annuler(HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(missionClientService.annuler(clientId(requete), missionId));
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
