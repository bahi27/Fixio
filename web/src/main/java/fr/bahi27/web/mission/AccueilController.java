package fr.bahi27.web.mission;

import fr.bahi27.application.mission.AccueilClient;
import fr.bahi27.application.mission.AccueilService;
import fr.bahi27.application.request.PhotosArtisansService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ecran d'accueil du client (role CLIENT) et de l'artisan (role ARTISAN), en un seul appel. */
@RestController
public class AccueilController {

  private final AccueilService accueilService;
  private final PhotosArtisansService photos;

  public AccueilController(AccueilService accueilService, PhotosArtisansService photos) {
    this.accueilService = accueilService;
    this.photos = photos;
  }

  @GetMapping("/api/clients/moi/accueil")
  public AccueilClientReponse client(HttpServletRequest requete) {
    AccueilClient accueil = accueilService.pourClient(moi(requete));
    return AccueilClientReponse.depuis(accueil, photos.versions(auteurs(accueil)));
  }

  @GetMapping("/api/artisans/moi/accueil")
  public AccueilArtisanReponse artisan(HttpServletRequest requete) {
    return AccueilArtisanReponse.depuis(accueilService.pourArtisan(moi(requete)));
  }

  private static List<Long> auteurs(AccueilClient accueil) {
    return accueil.demandes().stream()
        .flatMap(ligne -> ligne.artisansEnAttente().stream())
        .map(ProfilArtisan::getId)
        .distinct()
        .toList();
  }

  private static Long moi(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
