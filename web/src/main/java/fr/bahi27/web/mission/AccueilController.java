package fr.bahi27.web.mission;

import fr.bahi27.application.mission.AccueilService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ecran d'accueil du client (role CLIENT) et de l'artisan (role ARTISAN), en un seul appel. */
@RestController
public class AccueilController {

  private final AccueilService accueilService;

  public AccueilController(AccueilService accueilService) {
    this.accueilService = accueilService;
  }

  @GetMapping("/api/clients/moi/accueil")
  public AccueilClientReponse client(HttpServletRequest requete) {
    return AccueilClientReponse.depuis(accueilService.pourClient(moi(requete)));
  }

  @GetMapping("/api/artisans/moi/accueil")
  public AccueilArtisanReponse artisan(HttpServletRequest requete) {
    return AccueilArtisanReponse.depuis(accueilService.pourArtisan(moi(requete)));
  }

  private static Long moi(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
