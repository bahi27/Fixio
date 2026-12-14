package fr.bahi27.web.user;

import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.MotDePasseOublieService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Liens envoyes par email. Les trois routes /api/auth sont publiques (le jeton du lien fait foi) ;
 * le renvoi du lien de confirmation exige d'etre connecte.
 */
@RestController
@RequestMapping("/api")
public class CourrielCompteController {

  private final MotDePasseOublieService motDePasseOublieService;
  private final ConfirmationEmailService confirmationEmailService;

  public CourrielCompteController(
      MotDePasseOublieService motDePasseOublieService,
      ConfirmationEmailService confirmationEmailService) {
    this.motDePasseOublieService = motDePasseOublieService;
    this.confirmationEmailService = confirmationEmailService;
  }

  /** Toujours 202, que l'adresse existe ou non. */
  @PostMapping("/auth/mot-de-passe-oublie")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void demanderReinitialisation(@Valid @RequestBody MotDePasseOublieRequete corps) {
    motDePasseOublieService.demander(corps.email());
  }

  @PostMapping("/auth/reinitialisation")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void reinitialiser(@Valid @RequestBody ReinitialisationRequete corps) {
    motDePasseOublieService.reinitialiser(corps.jeton(), corps.motDePasse());
  }

  @PostMapping("/auth/confirmation-email")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void confirmer(@Valid @RequestBody ConfirmationEmailRequete corps) {
    confirmationEmailService.confirmer(corps.jeton());
  }

  @PostMapping("/utilisateurs/moi/confirmation-email")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void renvoyerConfirmation(HttpServletRequest requete) {
    confirmationEmailService.envoyer(UtilisateurCourant.depuis(requete).getId());
  }
}
