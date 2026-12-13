package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Verification des artisans : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin/artisans")
public class AdminArtisanController {

  private final ProfilArtisanService profilArtisanService;

  public AdminArtisanController(ProfilArtisanService profilArtisanService) {
    this.profilArtisanService = profilArtisanService;
  }

  @GetMapping
  public PageReponse<ArtisanAVerifierReponse> lister(
      @RequestParam(defaultValue = "EN_ATTENTE") StatutVerification statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        profilArtisanService.listerParStatut(statut, pageRequete),
        pageRequete,
        ArtisanAVerifierReponse::depuis);
  }

  @PutMapping("/{profilId}/verification")
  public ProfilArtisanReponse verifier(
      @PathVariable Long profilId, @Valid @RequestBody VerificationArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(profilArtisanService.verifier(profilId, corps.statut()));
  }
}
