package fr.bahi27.web.rgpd;

import fr.bahi27.application.rgpd.ExportDonneesService;
import fr.bahi27.application.rgpd.SuppressionCompteService;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Droits RGPD du titulaire connecte : export de ses donnees et suppression de son compte. */
@RestController
@RequestMapping("/api/utilisateurs/moi")
public class DonneesPersonnellesController {

  static final String NOM_FICHIER = "mes-donnees-fixio.json";

  private final ExportDonneesService exportDonneesService;
  private final SuppressionCompteService suppressionCompteService;
  private final CookieSession cookie;

  public DonneesPersonnellesController(
      ExportDonneesService exportDonneesService,
      SuppressionCompteService suppressionCompteService,
      CookieSession cookie) {
    this.exportDonneesService = exportDonneesService;
    this.suppressionCompteService = suppressionCompteService;
    this.cookie = cookie;
  }

  /** Telecharge en piece jointe, jamais mis en cache. */
  @GetMapping("/export")
  public ResponseEntity<ExportDonneesReponse> exporter(HttpServletRequest requete) {
    Long utilisateurId = UtilisateurCourant.depuis(requete).getId();
    ExportDonneesReponse export =
        ExportDonneesReponse.depuis(exportDonneesService.exporter(utilisateurId), Instant.now());
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(NOM_FICHIER).build().toString())
        .header(HttpHeaders.CACHE_CONTROL, "no-store")
        .body(export);
  }

  @PostMapping("/suppression")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void supprimer(
      HttpServletRequest requete,
      HttpServletResponse reponse,
      @Valid @RequestBody SuppressionCompteRequete corps) {
    suppressionCompteService.supprimer(ActeurCourant.depuis(requete), corps.motDePasse());
    reponse.addHeader(HttpHeaders.SET_COOKIE, cookie.effacer());
  }
}
