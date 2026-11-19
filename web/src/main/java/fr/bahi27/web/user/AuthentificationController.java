package fr.bahi27.web.user;

import fr.bahi27.application.user.ConnexionResultat;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.user.Utilisateur;
import jakarta.validation.Valid;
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

  public AuthentificationController(
      InscriptionService inscriptionService, ConnexionService connexionService) {
    this.inscriptionService = inscriptionService;
    this.connexionService = connexionService;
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
}
