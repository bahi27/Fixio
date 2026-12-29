package fr.bahi27.web.request;

import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.PublicationDemandeService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Demandes du client connecte : role CLIENT exige, et uniquement ses propres demandes. */
@RestController
@RequestMapping("/api/clients/moi/demandes")
public class DemandeClientController {

  private final DemandeService demandeService;
  private final PublicationDemandeService publicationDemandeService;

  public DemandeClientController(
      DemandeService demandeService, PublicationDemandeService publicationDemandeService) {
    this.demandeService = demandeService;
    this.publicationDemandeService = publicationDemandeService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DemandeClientReponse creer(
      HttpServletRequest requete, @Valid @RequestBody DemandeRequete corps) {
    return DemandeClientReponse.depuis(
        demandeService.creer(clientId(requete), corps.versCommande()));
  }

  @GetMapping
  public PageReponse<DemandeClientReponse> lister(
      HttpServletRequest requete,
      @RequestParam(required = false) StatutDemande statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        demandeService.listerSiennes(clientId(requete), statut, pageRequete),
        pageRequete,
        DemandeClientReponse::depuis);
  }

  @GetMapping("/{demandeId}")
  public DemandeClientReponse consulter(HttpServletRequest requete, @PathVariable Long demandeId) {
    return DemandeClientReponse.depuis(
        demandeService.consulterSienne(clientId(requete), demandeId));
  }

  @PutMapping("/{demandeId}")
  public DemandeClientReponse modifier(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @Valid @RequestBody DemandeRequete corps) {
    return DemandeClientReponse.depuis(
        demandeService.modifier(clientId(requete), demandeId, corps.versCommande()));
  }

  @PostMapping("/{demandeId}/publication")
  public DemandeClientReponse publier(HttpServletRequest requete, @PathVariable Long demandeId) {
    return DemandeClientReponse.depuis(
        publicationDemandeService.publier(clientId(requete), demandeId));
  }

  @PostMapping("/{demandeId}/annulation")
  public DemandeClientReponse annuler(HttpServletRequest requete, @PathVariable Long demandeId) {
    return DemandeClientReponse.depuis(demandeService.annuler(clientId(requete), demandeId));
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
