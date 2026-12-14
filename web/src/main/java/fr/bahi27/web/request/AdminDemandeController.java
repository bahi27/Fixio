package fr.bahi27.web.request;

import fr.bahi27.application.request.ModerationDemandeService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Moderation des demandes et liste des offres : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin")
public class AdminDemandeController {

  private final ModerationDemandeService service;

  public AdminDemandeController(ModerationDemandeService service) {
    this.service = service;
  }

  @GetMapping("/demandes")
  public PageReponse<DemandeAdminReponse> listerDemandes(
      @RequestParam(required = false) StatutDemande statut,
      @RequestParam(required = false) Long specialiteId,
      @RequestParam(required = false) Long clientId,
      @RequestParam(required = false) Boolean masquee,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    FiltreDemandes filtre = new FiltreDemandes(statut, specialiteId, clientId, masquee);
    return PageReponse.depuis(
        service.listerDemandes(filtre, pageRequete), pageRequete, DemandeAdminReponse::depuis);
  }

  @GetMapping("/offres")
  public PageReponse<OffreAdminReponse> listerOffres(
      @RequestParam(required = false) StatutOffre statut,
      @RequestParam(required = false) Long demandeId,
      @RequestParam(required = false) Long artisanId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    FiltreOffres filtre = new FiltreOffres(statut, demandeId, artisanId);
    return PageReponse.depuis(
        service.listerOffres(filtre, pageRequete), pageRequete, OffreAdminReponse::depuis);
  }

  @PostMapping("/demandes/{demandeId}/masquage")
  public DemandeAdminReponse masquer(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @Valid @RequestBody(required = false) MasquageRequete corps) {
    String motif = corps == null ? null : corps.motif();
    return DemandeAdminReponse.depuis(
        service.masquer(ActeurCourant.depuis(requete), demandeId, motif));
  }

  @PostMapping("/demandes/{demandeId}/demasquage")
  public DemandeAdminReponse demasquer(HttpServletRequest requete, @PathVariable Long demandeId) {
    return DemandeAdminReponse.depuis(service.demasquer(ActeurCourant.depuis(requete), demandeId));
  }
}
