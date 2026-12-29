package fr.bahi27.application.notification;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Instant;
import java.util.List;

/**
 * Notifications, appelees apres la transaction du cas d'usage : une ligne dans l'interface pour
 * chaque compte actif, et un email si l'adresse est confirmee et que la categorie est choisie. Une
 * panne ici n'annule jamais l'action deja enregistree.
 */
public class NotificationService {

  private static final Logger JOURNAL = System.getLogger(NotificationService.class.getName());

  private final UtilisateurRepository utilisateurRepository;
  private final ProfilArtisanRepository profilArtisanRepository;
  private final NotificationRepository notifications;
  private final PreferencesNotificationRepository preferences;
  private final Courriel courriel;
  private final LiensApplication liens;

  public NotificationService(
      UtilisateurRepository utilisateurRepository,
      ProfilArtisanRepository profilArtisanRepository,
      NotificationRepository notifications,
      PreferencesNotificationRepository preferences,
      Courriel courriel,
      LiensApplication liens) {
    this.utilisateurRepository = utilisateurRepository;
    this.profilArtisanRepository = profilArtisanRepository;
    this.notifications = notifications;
    this.preferences = preferences;
    this.courriel = courriel;
    this.liens = liens;
  }

  public void nouvelleDemande(List<Long> artisanIds, Long demandeId) {
    artisanIds.forEach(id -> notifier(id, TypeNotification.NOUVELLE_DEMANDE, demandeId));
  }

  /** La notification garde l'offre : son prix et son artisan sont relus a l'affichage. */
  public void nouvelleOffre(Long clientId, Long demandeId, Long offreId) {
    protege(() -> envoyer(clientId, TypeNotification.NOUVELLE_OFFRE, demandeId, offreId, true));
  }

  public void offreAcceptee(Long profilArtisanId, Long missionId) {
    versArtisan(profilArtisanId, TypeNotification.OFFRE_ACCEPTEE, missionId);
  }

  public void nouvelAvis(Long profilArtisanId, Long avisId) {
    versArtisan(profilArtisanId, TypeNotification.NOUVEL_AVIS, avisId);
  }

  /** Planifiee, demarree, terminee ou annulee : previent l'autre participant. */
  public void missionModifiee(Long destinataireId, TypeNotification type, Long missionId) {
    notifier(destinataireId, type, missionId);
  }

  /** Meme chose quand le destinataire est l'artisan, connu par son profil. */
  public void missionModifieePourArtisan(
      Long profilArtisanId, TypeNotification type, Long missionId) {
    versArtisan(profilArtisanId, type, missionId);
  }

  /** Pas de rafale : un seul email tant qu'un message de cette mission reste non lu. */
  public void nouveauMessage(Long destinataireId, Long missionId, Long messageId) {
    protege(
        () -> {
          TypeNotification type = TypeNotification.NOUVEAU_MESSAGE;
          boolean dejaPrevenu = notifications.existeNonLue(destinataireId, type, missionId);
          envoyer(destinataireId, type, missionId, messageId, !dejaPrevenu);
        });
  }

  private void versArtisan(Long profilArtisanId, TypeNotification type, Long cibleId) {
    protege(
        () ->
            profilArtisanRepository
                .trouverParId(profilArtisanId)
                .map(ProfilArtisan::getUtilisateurId)
                .ifPresent(utilisateurId -> envoyer(utilisateurId, type, cibleId, null, true)));
  }

  private void notifier(Long utilisateurId, TypeNotification type, Long cibleId) {
    protege(() -> envoyer(utilisateurId, type, cibleId, null, true));
  }

  private void envoyer(
      Long utilisateurId, TypeNotification type, Long cibleId, Long objetId, boolean email) {
    utilisateurRepository
        .trouverParId(utilisateurId)
        .filter(u -> u.getStatut() == StatutUtilisateur.ACTIF)
        .ifPresent(
            u -> {
              notifications.sauvegarder(
                  Notification.nouvelle(u.getId(), type, cibleId, objetId, Instant.now()));
              if (email && accepteCourriel(u, type)) {
                courriel.envoyer(message(u, type, cibleId));
              }
            });
  }

  private boolean accepteCourriel(Utilisateur utilisateur, TypeNotification type) {
    PreferencesNotification choix =
        preferences
            .trouverParUtilisateur(utilisateur.getId())
            .orElseGet(() -> PreferencesNotification.parDefaut(utilisateur.getId()));
    return utilisateur.estEmailConfirme() && choix.accepteCourriel(type.categorie());
  }

  private MessageCourriel message(Utilisateur u, TypeNotification type, Long cibleId) {
    String corps =
        "Bonjour,\n\n"
            + TextesNotification.phrase(type, cibleId)
            + "\nVoir la page : "
            + TextesNotification.lien(liens, type, cibleId, u.getRole())
            + "\n\nChoisir les e-mails reçus : "
            + liens.preferences()
            + "\n";
    return new MessageCourriel(u.getEmail(), TextesNotification.sujet(type), corps);
  }

  /** L'action est deja enregistree : une panne de notification est journalisee, sans detail. */
  private static void protege(Runnable notification) {
    try {
      notification.run();
    } catch (RuntimeException panne) {
      JOURNAL.log(Level.WARNING, "Notification non enregistree : " + panne.getClass().getName());
    }
  }
}
