package fr.bahi27.web.user;

import fr.bahi27.application.user.MotDePasseService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'utilisateur connecte : uniquement ses propres donnees. */
@RestController
@RequestMapping("/api/utilisateurs/moi")
public class ProfilController {

  private final ProfilService profilService;

  private final MotDePasseService motDePasseService;

  private final CookieSession cookie;

  public ProfilController(
      ProfilService profilService, MotDePasseService motDePasseService, CookieSession cookie) {
    this.cookie = cookie;
    this.profilService = profilService;
    this.motDePasseService = motDePasseService;
  }

  @GetMapping
  public UtilisateurReponse consulter(HttpServletRequest requete) {
    Long utilisateurId = UtilisateurCourant.depuis(requete).getId();
    return UtilisateurReponse.depuis(profilService.consulter(utilisateurId));
  }

  @PutMapping
  public UtilisateurReponse modifier(
      HttpServletRequest requete, @Valid @RequestBody ModificationProfilRequete corps) {
    Long utilisateurId = UtilisateurCourant.depuis(requete).getId();
    return UtilisateurReponse.depuis(profilService.modifier(utilisateurId, corps.versCommande()));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void desactiver(HttpServletRequest requete, HttpServletResponse reponse) {
    profilService.desactiver(UtilisateurCourant.depuis(requete).getId());
    reponse.addHeader(HttpHeaders.SET_COOKIE, cookie.effacer());
  }

  /** Change le mot de passe et deconnecte tous les appareils de l'utilisateur. */
  @PutMapping("/mot-de-passe")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void changerMotDePasse(
      HttpServletRequest requete,
      HttpServletResponse reponse,
      @Valid @RequestBody ChangementMotDePasseRequete corps) {
    motDePasseService.changer(
        UtilisateurCourant.depuis(requete).getId(),
        corps.ancienMotDePasse(),
        corps.nouveauMotDePasse());
    reponse.addHeader(HttpHeaders.SET_COOKIE, cookie.effacer());
  }
}
