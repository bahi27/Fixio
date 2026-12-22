package fr.bahi27.web.request;

import fr.bahi27.application.request.OffreArtisanService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.request.StatutOffre;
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

/** Offres de l'artisan connecte : role ARTISAN, uniquement les siennes. */
@RestController
@RequestMapping("/api/artisans/moi")
public class OffreArtisanController {

  private final OffreArtisanService offreArtisanService;

  public OffreArtisanController(OffreArtisanService offreArtisanService) {
    this.offreArtisanService = offreArtisanService;
  }

  @PostMapping("/demandes/{demandeId}/offres")
  @ResponseStatus(HttpStatus.CREATED)
  public OffreArtisanReponse proposer(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @Valid @RequestBody OffreRequete corps) {
    return OffreArtisanReponse.depuis(
        offreArtisanService.proposer(artisanId(requete), demandeId, corps.versCommande()));
  }

  @GetMapping("/offres")
  public PageReponse<OffreArtisanReponse> lister(
      HttpServletRequest requete,
      @RequestParam(required = false) StatutOffre statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        offreArtisanService.listerSiennes(artisanId(requete), statut, pageRequete),
        pageRequete,
        OffreArtisanReponse::depuis);
  }

  @GetMapping("/offres/{offreId}")
  public OffreArtisanReponse consulter(HttpServletRequest requete, @PathVariable Long offreId) {
    return OffreArtisanReponse.depuis(
        offreArtisanService.consulterSienne(artisanId(requete), offreId));
  }

  @PutMapping("/offres/{offreId}")
  public OffreArtisanReponse modifier(
      HttpServletRequest requete,
      @PathVariable Long offreId,
      @Valid @RequestBody OffreRequete corps) {
    return OffreArtisanReponse.depuis(
        offreArtisanService.modifier(artisanId(requete), offreId, corps.versCommande()));
  }

  @PostMapping("/offres/{offreId}/retrait")
  public OffreArtisanReponse retirer(HttpServletRequest requete, @PathVariable Long offreId) {
    return OffreArtisanReponse.depuis(offreArtisanService.retirer(artisanId(requete), offreId));
  }

  private Long artisanId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
