package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.Optional;

/** Verifie les identifiants et delivre un jeton opaque valable une journee. */
public class ConnexionService {

  /** Meme message pour un email inconnu et un mot de passe faux : rien ne fuit. */
  public static final String MESSAGE_ECHEC = "Email ou mot de passe incorrect";

  /** Duree absolue : une session active n'est jamais prolongee. */
  public static final long DUREE_JETON_HEURES = 24;

  /**
   * Hash BCrypt d'un mot de passe jamais utilise. Il sert a faire le meme travail de calcul quand
   * l'email est inconnu, pour que la duree de reponse ne trahisse pas l'existence du compte.
   */
  private static final String HASH_FACTICE =
      "$2a$12$NIFaRBmFP7tE9f1E6AZwG.7GfKoryQ6ko8fngb/ZzcoMa/9ub3jiG";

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
    Optional<Utilisateur> trouve = chercherParEmail(email);
    String hash = trouve.map(Utilisateur::getMotDePasseHash).orElse(HASH_FACTICE);
    boolean motDePasseValide = passwordHasher.correspond(motDePasse, hash);
    if (trouve.isEmpty() || !motDePasseValide) {
      enregistrerEchec(trouve, maintenant);
      throw new RegleMetierException(MESSAGE_ECHEC);
    }
    Utilisateur utilisateur = trouve.get();
    utilisateur.verifierPeutSeConnecter(maintenant);
    utilisateur.reinitialiserEchecsConnexion();
    utilisateurRepository.sauvegarder(utilisateur);
    return new ConnexionResultat(creerJeton(utilisateur, maintenant), utilisateur);
  }

  /** Un email inutilisable ne trouve simplement aucun compte. */
  private Optional<Utilisateur> chercherParEmail(String email) {
    try {
      return utilisateurRepository.trouverParEmail(Utilisateur.normaliserEmail(email));
    } catch (RegleMetierException emailInvalide) {
      return Optional.empty();
    }
  }

  private void enregistrerEchec(Optional<Utilisateur> trouve, Instant maintenant) {
    trouve.ifPresent(
        utilisateur -> {
          utilisateur.enregistrerEchecConnexion(maintenant);
          utilisateurRepository.sauvegarder(utilisateur);
        });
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
