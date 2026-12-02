package fr.bahi27.web.request;

import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Offres recues sur une demande du client connecte : role CLIENT, ses demandes seulement. */
@RestController
@RequestMapping("/api/clients/moi/demandes/{demandeId}/offres")
public class OffreClientController {

  private final OffreClientService offreClientService;

  public OffreClientController(OffreClientService offreClientService) {
    this.offreClientService = offreClientService;
  }

  @GetMapping
  public PageReponse<OffreRecueReponse> lister(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        offreClientService.listerRecues(clientId(requete), demandeId, pageRequete),
        pageRequete,
        OffreRecueReponse::depuis);
  }

  @PostMapping("/{offreId}/acceptation")
  public AcceptationReponse accepter(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long offreId) {
    return AcceptationReponse.depuis(
        offreClientService.accepter(clientId(requete), demandeId, offreId));
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
