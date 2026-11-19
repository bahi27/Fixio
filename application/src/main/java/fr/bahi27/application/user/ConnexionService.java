package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;

/** Verifie les identifiants et delivre un jeton opaque valable une journee. */
public class ConnexionService {

  /** Meme message pour un email inconnu et un mot de passe faux : rien ne fuit. */
  public static final String MESSAGE_ECHEC = "Email ou mot de passe incorrect";

  static final long DUREE_JETON_HEURES = 24;

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;
  private final PasswordHasher passwordHasher;
  private final JetonService jetonService;

  public ConnexionService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher,
      JetonService jetonService) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
    this.passwordHasher = passwordHasher;
    this.jetonService = jetonService;
  }

  public ConnexionResultat connecter(String email, String motDePasse) {
    Instant maintenant = Instant.now();
    Utilisateur utilisateur =
        utilisateurRepository
            .trouverParEmail(email == null ? "" : email)
            .orElseThrow(() -> new RegleMetierException(MESSAGE_ECHEC));
    if (!passwordHasher.correspond(motDePasse, utilisateur.getMotDePasseHash())) {
      utilisateur.enregistrerEchecConnexion(maintenant);
      utilisateurRepository.sauvegarder(utilisateur);
      throw new RegleMetierException(MESSAGE_ECHEC);
    }
    utilisateur.verifierPeutSeConnecter(maintenant);
    utilisateur.reinitialiserEchecsConnexion();
    utilisateurRepository.sauvegarder(utilisateur);
    return new ConnexionResultat(creerJeton(utilisateur, maintenant), utilisateur);
  }

  private String creerJeton(Utilisateur utilisateur, Instant maintenant) {
    String jeton = jetonService.generer();
    jetonRepository.sauvegarder(
        new Jeton(
            utilisateur.getId(),
            jetonService.empreinte(jeton),
            maintenant,
            maintenant.plusSeconds(DUREE_JETON_HEURES * 3600)));
    return jeton;
  }
}
