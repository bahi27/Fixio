package fr.bahi27.web.user;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.application.user.ConnexionResultat;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Ouvert a tous : creation de compte et connexion. */
@RestController
@RequestMapping("/api/auth")
public class AuthentificationController {

  private final InscriptionService inscriptionService;
  private final ConnexionService connexionService;
  private final AuthentificationService authentificationService;
  private final CookieSession cookie;

  public AuthentificationController(
      InscriptionService inscriptionService,
      ConnexionService connexionService,
      AuthentificationService authentificationService,
      CookieSession cookie) {
    this.inscriptionService = inscriptionService;
    this.connexionService = connexionService;
    this.authentificationService = authentificationService;
    this.cookie = cookie;
  }

  @PostMapping("/inscription")
  @ResponseStatus(HttpStatus.CREATED)
  public UtilisateurReponse inscrire(@Valid @RequestBody InscriptionRequete requete) {
    Utilisateur cree = inscriptionService.inscrire(requete.versCommande());
    return UtilisateurReponse.depuis(cree);
  }

  @PostMapping("/connexion")
  public ConnexionReponse connecter(@Valid @RequestBody ConnexionRequete requete) {
    ConnexionResultat resultat = connexionService.connecter(requete.email(), requete.motDePasse());
    return new ConnexionReponse(
        resultat.jeton(), UtilisateurReponse.depuis(resultat.utilisateur()));
  }

  /** Ferme la session : le jeton presente ne vaut plus rien et le cookie du site est efface. */
  @PostMapping("/deconnexion")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deconnecter(HttpServletRequest requete, HttpServletResponse reponse) {
    authentificationService.deconnecter(UtilisateurCourant.jeton(requete));
    reponse.addHeader(HttpHeaders.SET_COOKIE, cookie.effacer());
  }
}
