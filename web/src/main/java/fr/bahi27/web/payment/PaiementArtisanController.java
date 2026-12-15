package fr.bahi27.web.payment;

import fr.bahi27.application.payment.SequestreService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/artisans/moi")
public class PaiementArtisanController {

  private final SequestreService service;

  public PaiementArtisanController(SequestreService service) {
    this.service = service;
  }

  @GetMapping("/missions/{missionId}/paiement")
  public PaiementDeLaMissionReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return PaiementDeLaMissionReponse.depuis(
        service.estActif(), service.consulterPourArtisan(utilisateurId(requete), missionId));
  }

  @GetMapping("/paiements")
  public PageReponse<PaiementReponse> lister(
      HttpServletRequest requete,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.listerPourArtisan(utilisateurId(requete), pageRequete),
        pageRequete,
        PaiementReponse::depuis);
  }

  /** Versements recus ou attendus, avec la commission retenue. */
  @GetMapping("/versements")
  public PageReponse<VersementReponse> listerVersements(
      HttpServletRequest requete,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.listerVersementsPourArtisan(utilisateurId(requete), pageRequete),
        pageRequete,
        VersementReponse::depuis);
  }

  @GetMapping("/versements/{missionId}")
  public VersementReponse consulterVersement(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return VersementReponse.depuis(
        service.consulterVersementPourArtisan(utilisateurId(requete), missionId));
  }

  private static Long utilisateurId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
