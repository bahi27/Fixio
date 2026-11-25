package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ProfilArtisanService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Verification des artisans : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin/artisans")
public class AdminArtisanController {

  private final ProfilArtisanService profilArtisanService;

  public AdminArtisanController(ProfilArtisanService profilArtisanService) {
    this.profilArtisanService = profilArtisanService;
  }

  @PutMapping("/{profilId}/verification")
  public ProfilArtisanReponse verifier(
      @PathVariable Long profilId, @Valid @RequestBody VerificationArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(profilArtisanService.verifier(profilId, corps.statut()));
  }
}
