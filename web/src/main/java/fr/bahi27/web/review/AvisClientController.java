package fr.bahi27.web.review;

import fr.bahi27.application.review.AvisService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Avis du client connecte sur l'artisan d'une de ses missions terminees : role CLIENT. */
@RestController
@RequestMapping("/api/clients/moi/missions/{missionId}/avis")
public class AvisClientController {

  private final AvisService avisService;

  public AvisClientController(AvisService avisService) {
    this.avisService = avisService;
  }

  @GetMapping
  public AvisDeLaMissionReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return new AvisDeLaMissionReponse(
        avisService
            .consulterSien(clientId(requete), missionId)
            .map(AvisReponse::depuis)
            .orElse(null));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AvisReponse deposer(
      HttpServletRequest requete,
      @PathVariable Long missionId,
      @Valid @RequestBody AvisRequete corps) {
    return AvisReponse.depuis(
        avisService.deposer(clientId(requete), missionId, corps.note(), corps.commentaire()));
  }

  private static Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
