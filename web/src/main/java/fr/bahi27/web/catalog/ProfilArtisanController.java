package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'artisan connecte : role ARTISAN exige, et uniquement son propre profil. */
@RestController
@RequestMapping("/api/artisans/moi/profil")
public class ProfilArtisanController {

  private final ProfilArtisanService profilArtisanService;

  public ProfilArtisanController(ProfilArtisanService profilArtisanService) {
    this.profilArtisanService = profilArtisanService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ProfilArtisanReponse creer(
      HttpServletRequest requete, @Valid @RequestBody CreationProfilArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(
        profilArtisanService.creer(utilisateurId(requete), corps.versCommande()));
  }

  @GetMapping
  public ProfilArtisanReponse consulter(HttpServletRequest requete) {
    return ProfilArtisanReponse.depuis(profilArtisanService.consulter(utilisateurId(requete)));
  }

  @PutMapping
  public ProfilArtisanReponse modifier(
      HttpServletRequest requete, @Valid @RequestBody ModificationProfilArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(
        profilArtisanService.modifier(utilisateurId(requete), corps.versCommande()));
  }

  @PutMapping("/siret")
  public ProfilArtisanReponse changerSiret(
      HttpServletRequest requete, @Valid @RequestBody ChangementSiretRequete corps) {
    return ProfilArtisanReponse.depuis(
        profilArtisanService.changerSiret(utilisateurId(requete), corps.numeroSiret()));
  }

  /** Remplace les specialites du profil : tarif indicatif et annees d'experience compris. */
  @PutMapping("/specialites")
  public ProfilArtisanReponse definirSpecialites(
      HttpServletRequest requete, @Valid @RequestBody SpecialitesArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(
        profilArtisanService.definirSpecialites(utilisateurId(requete), corps.versCommandes()));
  }

  /** Le client paie l'artisan directement : il voit ces moyens sur chaque offre. */
  @PutMapping("/moyens-paiement")
  public ProfilArtisanReponse choisirMoyensPaiement(
      HttpServletRequest requete, @Valid @RequestBody MoyensPaiementRequete corps) {
    return ProfilArtisanReponse.depuis(
        profilArtisanService.choisirMoyensPaiement(utilisateurId(requete), corps.moyensPaiement()));
  }

  private Long utilisateurId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
