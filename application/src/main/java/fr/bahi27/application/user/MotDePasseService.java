package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.RegleMotDePasse;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;

/** Changement de mot de passe : l'ancien est exige, tous les jetons sont revoques ensuite. */
public class MotDePasseService {

  public static final String MESSAGE_ANCIEN_INCORRECT = "Ancien mot de passe incorrect";

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;
  private final PasswordHasher passwordHasher;

  public MotDePasseService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
    this.passwordHasher = passwordHasher;
  }

  public void changer(Long utilisateurId, String ancienMotDePasse, String nouveauMotDePasse) {
    Utilisateur utilisateur =
        utilisateurRepository
            .trouverParId(utilisateurId)
            .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    if (!passwordHasher.correspond(ancienMotDePasse, utilisateur.getMotDePasseHash())) {
      throw new RegleMetierException(MESSAGE_ANCIEN_INCORRECT);
    }
    RegleMotDePasse.valider(nouveauMotDePasse);
    utilisateur.changerMotDePasse(passwordHasher.hacher(nouveauMotDePasse));
    utilisateurRepository.sauvegarder(utilisateur);
    // Un mot de passe change doit deconnecter les autres appareils.
    jetonRepository.supprimerTousPourUtilisateur(utilisateurId);
  }
}
