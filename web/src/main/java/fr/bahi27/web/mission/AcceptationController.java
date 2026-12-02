package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Accepter une offre cree la mission : la route vit donc ici, car request ne depend jamais de
 * mission. Role CLIENT, ses demandes seulement.
 */
@RestController
public class AcceptationController {

  private final MissionService missionService;

  public AcceptationController(MissionService missionService) {
    this.missionService = missionService;
  }

  @PostMapping("/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation")
  public AcceptationReponse accepter(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long offreId) {
    Long clientId = UtilisateurCourant.depuis(requete).getId();
    return AcceptationReponse.depuis(
        missionService.creerDepuisAcceptation(clientId, demandeId, offreId));
  }
}
