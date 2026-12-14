package fr.bahi27.web.review;

import fr.bahi27.application.review.AvisService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Avis visibles recus par l'artisan connecte : role ARTISAN. */
@RestController
@RequestMapping("/api/artisans/moi/avis")
public class AvisArtisanController {

  private final AvisService avisService;

  public AvisArtisanController(AvisService avisService) {
    this.avisService = avisService;
  }

  @GetMapping
  public PageReponse<AvisReponse> lister(
      HttpServletRequest requete,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    Long utilisateurId = UtilisateurCourant.depuis(requete).getId();
    return PageReponse.depuis(
        avisService.listerRecus(utilisateurId, pageRequete), pageRequete, AvisReponse::depuis);
  }
}
