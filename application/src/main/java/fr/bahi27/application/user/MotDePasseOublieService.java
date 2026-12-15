package fr.bahi27.application.user;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.RegleMotDePasse;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.UsageJeton;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.Optional;

/**
 * Mot de passe oublie : lien a usage unique valable 1 h. La demande ne dit jamais si l'adresse
 * existe ; la reinitialisation deconnecte tous les appareils.
 */
public class MotDePasseOublieService {

  static final String SUJET = "Réinitialisation de votre mot de passe";

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;
  private final PasswordHasher passwordHasher;
  private final EmissionJetonCourriel emission;
  private final Courriel courriel;
  private final LiensApplication liens;
  private final Transaction transaction;

  public MotDePasseOublieService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
    this.passwordHasher = passwordHasher;
    this.emission = emission;
    this.courriel = courriel;
    this.liens = liens;
    this.transaction = transaction;
  }

  /** Meme effet visible que l'adresse existe ou non : rien n'est renvoye a l'appelant. */
  public void demander(String email) {
    String normalise = Utilisateur.normaliserEmail(email);
    transaction.executer(() -> preparer(normalise)).ifPresent(courriel::envoyer);
  }

  private Optional<MessageCourriel> preparer(String email) {
    return utilisateurRepository
        .trouverParEmail(email)
        .filter(u -> u.getStatut() == StatutUtilisateur.ACTIF)
        .map(u -> new MessageCourriel(u.getEmail(), SUJET, corps(emettre(u))));
  }

  private String emettre(Utilisateur utilisateur) {
    return emission.emettre(
        utilisateur.getId(), UsageJeton.REINITIALISATION_MOT_DE_PASSE, Instant.now());
  }

  private String corps(String jeton) {
    return "Bonjour,\n\nPour choisir un nouveau mot de passe, ouvrez ce lien (valable 1 heure,"
        + " utilisable une seule fois) :\n"
        + liens.reinitialisation(jeton)
        + "\n\nSi vous n'avez rien demandé, ignorez ce message : votre mot de passe ne change pas.\n";
  }

  /** Le lien recu par email prouve aussi la possession de l'adresse : elle devient confirmee. */
  public void reinitialiser(String jeton, String nouveauMotDePasse) {
    RegleMotDePasse.valider(nouveauMotDePasse);
    String hash = passwordHasher.hacher(nouveauMotDePasse);
    transaction.executer(
        () -> {
          Instant maintenant = Instant.now();
          JetonCourriel consomme =
              emission.consommer(jeton, UsageJeton.REINITIALISATION_MOT_DE_PASSE, maintenant);
          Utilisateur utilisateur = compteActif(consomme.getUtilisateurId());
          utilisateur.changerMotDePasse(hash);
          utilisateur.reinitialiserEchecsConnexion();
          utilisateur.confirmerEmail(maintenant);
          utilisateurRepository.sauvegarder(utilisateur);
          jetonRepository.supprimerTousPourUtilisateur(utilisateur.getId());
          return null;
        });
  }

  private Utilisateur compteActif(Long utilisateurId) {
    return utilisateurRepository
        .trouverParId(utilisateurId)
        .filter(u -> u.getStatut() == StatutUtilisateur.ACTIF)
        .orElseThrow(() -> new RegleMetierException(JetonCourriel.LIEN_INVALIDE));
  }
}
