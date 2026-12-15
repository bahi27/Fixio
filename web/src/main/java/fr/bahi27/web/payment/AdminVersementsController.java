package fr.bahi27.web.payment;

import fr.bahi27.application.payment.CompteVersementService;
import fr.bahi27.application.payment.VersementService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.StatutTransfert;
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

/**
 * Tableau de bord des versements : comptes des artisans, transferts, echecs, relance, annulation.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminVersementsController {

  private final VersementService versements;
  private final CompteVersementService comptes;

  public AdminVersementsController(VersementService versements, CompteVersementService comptes) {
    this.versements = versements;
    this.comptes = comptes;
  }

  @GetMapping("/comptes-versement")
  public PageReponse<CompteVersementAdminReponse> listerComptes(
      @RequestParam(required = false) EtatCompteVersement etat,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        comptes.lister(etat, pageRequete), pageRequete, CompteVersementAdminReponse::depuis);
  }

  @GetMapping("/versements")
  public PageReponse<VersementAdminReponse> listerVersements(
      @RequestParam(required = false) StatutTransfert statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        versements.lister(statut, pageRequete), pageRequete, VersementAdminReponse::depuis);
  }

  /** Nouvelle tentative tout de suite, meme au-dela du plafond de tentatives automatiques. */
  @PostMapping("/versements/{versementId}/relance")
  public VersementAdminReponse relancer(
      HttpServletRequest requete, @PathVariable Long versementId) {
    return VersementAdminReponse.depuis(
        versements.relancer(ActeurCourant.depuis(requete), versementId));
  }

  /** Reprend chez le prestataire un versement deja fait, avant un remboursement au client. */
  @PostMapping("/versements/{versementId}/annulation")
  public VersementAdminReponse annuler(HttpServletRequest requete, @PathVariable Long versementId) {
    return VersementAdminReponse.depuis(
        versements.annuler(ActeurCourant.depuis(requete), versementId));
  }
}
