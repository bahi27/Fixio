package fr.bahi27.application.user;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.Optional;

/** Retrouve l'utilisateur derriere un jeton, ou rien si le jeton ne vaut plus. */
public class AuthentificationService {

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;
  private final JetonService jetonService;

  public AuthentificationService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      JetonService jetonService) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
    this.jetonService = jetonService;
  }

  public Optional<Utilisateur> authentifier(String jeton) {
    if (jeton == null || jeton.isBlank()) {
      return Optional.empty();
    }
    Instant maintenant = Instant.now();
    return jetonRepository
        .trouverParEmpreinte(jetonService.empreinte(jeton))
        .filter(trouve -> trouve.estValide(maintenant))
        .map(Jeton::getUtilisateurId)
        .flatMap(utilisateurRepository::trouverParId)
        .filter(utilisateur -> utilisateur.getStatut() == StatutUtilisateur.ACTIF);
  }

  /** Deconnexion : le jeton presente est efface, il ne pourra plus servir. */
  public void deconnecter(String jeton) {
    if (jeton == null || jeton.isBlank()) {
      return;
    }
    jetonRepository.supprimerParEmpreinte(jetonService.empreinte(jeton));
  }
}
