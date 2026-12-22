package fr.bahi27.web.payment;

import fr.bahi27.application.payment.AdministrationPaiementsService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.StatutPaiement;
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

@RestController
@RequestMapping("/api/admin/paiements")
public class AdminPaiementsController {

  private final AdministrationPaiementsService service;

  public AdminPaiementsController(AdministrationPaiementsService service) {
    this.service = service;
  }

  @GetMapping
  public PageReponse<PaiementAdminReponse> lister(
      @RequestParam(required = false) StatutPaiement statut,
      @RequestParam(required = false) Boolean litige,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.lister(new FiltrePaiements(statut, litige), pageRequete),
        pageRequete,
        PaiementAdminReponse::depuis);
  }

  @GetMapping("/{paiementId}")
  public PaiementAdminReponse consulter(@PathVariable Long paiementId) {
    return PaiementAdminReponse.depuis(service.consulter(paiementId));
  }

  @PostMapping("/{paiementId}/liberation")
  public PaiementAdminReponse liberer(HttpServletRequest requete, @PathVariable Long paiementId) {
    return PaiementAdminReponse.depuis(service.liberer(ActeurCourant.depuis(requete), paiementId));
  }

  @PostMapping("/{paiementId}/remboursement")
  public PaiementAdminReponse rembourser(
      HttpServletRequest requete, @PathVariable Long paiementId) {
    return PaiementAdminReponse.depuis(
        service.rembourser(ActeurCourant.depuis(requete), paiementId));
  }
}
