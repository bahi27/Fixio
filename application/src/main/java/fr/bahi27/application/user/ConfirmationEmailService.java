package fr.bahi27.application.user;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.UsageJeton;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.Optional;

/** Confirmation de l'adresse email : lien envoye a l'inscription ou sur demande, valable 48 h. */
public class ConfirmationEmailService {

  static final String SUJET = "Confirmez votre adresse e-mail";

  private final UtilisateurRepository utilisateurRepository;
  private final EmissionJetonCourriel emission;
  private final Courriel courriel;
  private final LiensApplication liens;
  private final Transaction transaction;

  public ConfirmationEmailService(
      UtilisateurRepository utilisateurRepository,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.emission = emission;
    this.courriel = courriel;
    this.liens = liens;
    this.transaction = transaction;
  }

  /** Sans effet si l'adresse est deja confirmee. L'email part apres la transaction. */
  public void envoyer(Long utilisateurId) {
    transaction.executer(() -> preparer(utilisateurId)).ifPresent(courriel::envoyer);
  }

  private Optional<MessageCourriel> preparer(Long utilisateurId) {
    Utilisateur utilisateur =
        utilisateurRepository
            .trouverParId(utilisateurId)
            .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    if (utilisateur.estEmailConfirme()) {
      return Optional.empty();
    }
    String jeton = emission.emettre(utilisateurId, UsageJeton.CONFIRMATION_EMAIL, Instant.now());
    return Optional.of(new MessageCourriel(utilisateur.getEmail(), SUJET, corps(jeton)));
  }

  private String corps(String jeton) {
    return "Bonjour,\n\nPour confirmer votre adresse e-mail, ouvrez ce lien (valable 48 heures) :\n"
        + liens.confirmationEmail(jeton)
        + "\n\nSi vous n'êtes pas à l'origine de cette inscription, ignorez ce message.\n";
  }

  public void confirmer(String jeton) {
    transaction.executer(
        () -> {
          Instant maintenant = Instant.now();
          JetonCourriel consomme =
              emission.consommer(jeton, UsageJeton.CONFIRMATION_EMAIL, maintenant);
          Utilisateur utilisateur =
              utilisateurRepository
                  .trouverParId(consomme.getUtilisateurId())
                  .orElseThrow(() -> new RegleMetierException(JetonCourriel.LIEN_INVALIDE));
          utilisateur.confirmerEmail(maintenant);
          return utilisateurRepository.sauvegarder(utilisateur);
        });
  }
}
