package fr.bahi27.web.request;

import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.request.OffreRecue;
import fr.bahi27.application.request.PhotosArtisansService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.web.common.AdressePhoto;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.Telechargement;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Offres recues sur une demande du client connecte : role CLIENT, ses demandes seulement. */
@RestController
@RequestMapping("/api/clients/moi/demandes/{demandeId}/offres")
public class OffreClientController {

  private final OffreClientService offreClientService;
  private final PhotosArtisansService photos;

  public OffreClientController(
      OffreClientService offreClientService, PhotosArtisansService photos) {
    this.offreClientService = offreClientService;
    this.photos = photos;
  }

  @GetMapping
  public PageReponse<OffreRecueReponse> lister(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    PageResultat<OffreRecue> recues =
        offreClientService.listerRecues(clientId(requete), demandeId, pageRequete);
    Map<Long, String> versions = versions(recues.elements());
    return PageReponse.depuis(recues, pageRequete, recue -> reponse(recue, versions));
  }

  @GetMapping("/{offreId}")
  public OffreRecueReponse consulter(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long offreId) {
    OffreRecue recue = offreClientService.consulterRecue(clientId(requete), demandeId, offreId);
    return reponse(recue, versions(List.of(recue)));
  }

  /** Photo de l'artisan qui a fait l'offre. */
  @GetMapping("/{offreId}/photo")
  public ResponseEntity<InputStreamResource> photo(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long offreId) {
    return Telechargement.prive(photos.lire(clientId(requete), demandeId, offreId));
  }

  private Map<Long, String> versions(List<OffreRecue> recues) {
    return photos.versions(recues.stream().map(recue -> recue.offre().getArtisanId()).toList());
  }

  private static OffreRecueReponse reponse(OffreRecue recue, Map<Long, String> versions) {
    Offre offre = recue.offre();
    String version = versions.get(offre.getArtisanId());
    return OffreRecueReponse.depuis(
        recue, AdressePhoto.artisanDeLOffre(offre.getDemandeId(), offre.getId(), version));
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
