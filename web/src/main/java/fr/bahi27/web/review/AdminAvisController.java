package fr.bahi27.web.review;

import fr.bahi27.application.review.ModerationAvisService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Moderation des avis par l'ADMIN : liste de tous les avis et masquage. */
@RestController
@RequestMapping("/api/admin/avis")
public class AdminAvisController {

  private final ModerationAvisService service;

  public AdminAvisController(ModerationAvisService service) {
    this.service = service;
  }

  @GetMapping
  public PageReponse<AvisAdminReponse> lister(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(service.lister(pageRequete), pageRequete, AvisAdminReponse::depuis);
  }

  @PostMapping("/{avisId}/masquer")
  public AvisAdminReponse masquer(HttpServletRequest requete, @PathVariable Long avisId) {
    return AvisAdminReponse.depuis(service.masquer(ActeurCourant.depuis(requete), avisId));
  }
}
