package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Recherche d'artisans : reservee aux utilisateurs connectes, uniquement des donnees publiques. */
@RestController
@RequestMapping("/api")
public class RechercheArtisanController {

  private final ProfilArtisanService profilArtisanService;

  public RechercheArtisanController(ProfilArtisanService profilArtisanService) {
    this.profilArtisanService = profilArtisanService;
  }

  /** Parametres obligatoires mais facultatifs ici : le service renvoie le message metier en 400. */
  @GetMapping("/artisans")
  public PageReponse<ArtisanPublicReponse> rechercher(
      @RequestParam(required = false) Long specialiteId,
      @RequestParam(required = false) String ville,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        profilArtisanService.rechercherArtisans(specialiteId, ville, pageRequete),
        pageRequete,
        ArtisanPublicReponse::depuis);
  }
}
