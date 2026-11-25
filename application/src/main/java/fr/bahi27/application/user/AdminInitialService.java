package fr.bahi27.application.user;

import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.RegleMotDePasse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.Optional;

/**
 * Cree le tout premier compte administrateur a partir de la configuration.
 *
 * <p>Le role ADMIN n'est jamais attribuable par l'API : ce chemin est le seul.
 */
public class AdminInitialService {

  private final UtilisateurRepository utilisateurRepository;
  private final PasswordHasher passwordHasher;

  public AdminInitialService(
      UtilisateurRepository utilisateurRepository, PasswordHasher passwordHasher) {
    this.utilisateurRepository = utilisateurRepository;
    this.passwordHasher = passwordHasher;
  }

  /** Cree l'administrateur s'il est configure et absent ; ne fait rien sinon. */
  public Optional<Utilisateur> creerSiAbsent(String email, String motDePasse) {
    if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
      return Optional.empty();
    }
    RegleMotDePasse.valider(motDePasse);
    String emailNormalise = Utilisateur.normaliserEmail(email);
    if (utilisateurRepository.trouverParEmail(emailNormalise).isPresent()) {
      return Optional.empty();
    }
    Utilisateur administrateur =
        new Utilisateur(
            emailNormalise,
            passwordHasher.hacher(motDePasse),
            "Administrateur",
            "Initial",
            null,
            Role.ADMIN);
    return Optional.of(utilisateurRepository.sauvegarder(administrateur));
  }
}
