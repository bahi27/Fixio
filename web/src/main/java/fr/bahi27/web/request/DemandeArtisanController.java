package fr.bahi27.web.request;

import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.application.request.PieceJointeService;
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

/** Demandes accessibles a l'artisan connecte : role ARTISAN, profil verifie pour la liste. */
@RestController
@RequestMapping("/api/artisans/moi/demandes")
public class DemandeArtisanController {

  private final DemandeArtisanService demandeArtisanService;
  private final PieceJointeService pieceJointeService;

  public DemandeArtisanController(
      DemandeArtisanService demandeArtisanService, PieceJointeService pieceJointeService) {
    this.demandeArtisanService = demandeArtisanService;
    this.pieceJointeService = pieceJointeService;
  }

  @GetMapping
  public PageReponse<DemandeArtisanReponse> lister(
      HttpServletRequest requete,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        demandeArtisanService.listerPubliees(artisanId(requete), pageRequete),
        pageRequete,
        DemandeArtisanReponse::depuis);
  }

  @GetMapping("/{demandeId}")
  public DemandeArtisanDetailReponse consulter(
      HttpServletRequest requete, @PathVariable Long demandeId) {
    Long artisanId = artisanId(requete);
    DemandeArtisanReponse demande =
        DemandeArtisanReponse.depuis(demandeArtisanService.consulter(artisanId, demandeId));
    return new DemandeArtisanDetailReponse(
        demande,
        pieceJointeService.listerPourArtisan(artisanId, demandeId).stream()
            .map(PieceJointeReponse::depuis)
            .toList());
  }

  private Long artisanId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
