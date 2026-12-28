package fr.bahi27.application.user;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;

/**
 * Changer d'adresse e-mail : le mot de passe est exige, et l'adresse du compte ne change qu'apres
 * le clic sur le lien envoye a la nouvelle adresse (ConfirmationEmailService.confirmer).
 */
public class ChangementEmailService {

  static final String SUJET = "Confirmez votre nouvelle adresse e-mail";
  static final String ADRESSE_PRISE = "Cet email est deja utilise";
  static final String MOT_DE_PASSE_INCORRECT = "Mot de passe incorrect";
  static final String MEME_ADRESSE = "C'est deja l'adresse de votre compte";

  private final UtilisateurRepository utilisateurRepository;
  private final PasswordHasher passwordHasher;
  private final EmissionJetonCourriel emission;
  private final Courriel courriel;
  private final LiensApplication liens;
  private final Transaction transaction;

  public ChangementEmailService(
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.passwordHasher = passwordHasher;
    this.emission = emission;
    this.courriel = courriel;
    this.liens = liens;
    this.transaction = transaction;
  }

  /** L'email part apres la transaction, a la nouvelle adresse seulement. */
  public void demander(Long utilisateurId, String nouvelEmail, String motDePasse) {
    courriel.envoyer(transaction.executer(() -> preparer(utilisateurId, nouvelEmail, motDePasse)));
  }

  private MessageCourriel preparer(Long utilisateurId, String nouvelEmail, String motDePasse) {
    Utilisateur utilisateur =
        utilisateurRepository
            .trouverParId(utilisateurId)
            .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    if (!passwordHasher.correspond(motDePasse, utilisateur.getMotDePasseHash())) {
      throw new RegleMetierException(MOT_DE_PASSE_INCORRECT);
    }
    String cible = Utilisateur.normaliserEmail(nouvelEmail);
    verifierCible(utilisateur, cible);
    String jeton = emission.emettreVers(utilisateurId, cible, Instant.now());
    return new MessageCourriel(cible, SUJET, corps(jeton));
  }

  private void verifierCible(Utilisateur utilisateur, String cible) {
    if (cible.equals(utilisateur.getEmail())) {
      throw new RegleMetierException(MEME_ADRESSE);
    }
    if (utilisateurRepository.trouverParEmail(cible).isPresent()) {
      throw new RegleMetierException(ADRESSE_PRISE);
    }
  }

  private String corps(String jeton) {
    return "Bonjour,\n\nPour utiliser cette adresse sur votre compte, ouvrez ce lien"
        + " (valable 24 heures) :\n"
        + liens.confirmationEmail(jeton)
        + "\n\nSi vous n'avez rien demandé, ignorez ce message : rien ne change.\n";
  }
}
