package fr.bahi27.application.messaging;

import fr.bahi27.application.mission.Participation;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.function.BiConsumer;

/**
 * Conversation d'une mission entre son client et son artisan. On ecrit tant que la mission est
 * planifiee ou en cours ; ensuite elle se lit seulement. L'autre participant est prevenu apres la
 * transaction.
 */
public class MessagerieService {

  static final String CONVERSATION_CLOSE =
      "La mission est finie : la conversation se lit seulement";

  private final MessageMissionRepository messages;
  private final NotificationRepository notifications;
  private final ParticipationMission participationMission;
  private final Transaction transaction;
  private final BiConsumer<Long, MessageMission> prevenir;

  /**
   * @param prevenir recoit le compte destinataire et le message, apres chaque nouveau message
   */
  public MessagerieService(
      MessageMissionRepository messages,
      NotificationRepository notifications,
      ParticipationMission participationMission,
      Transaction transaction,
      BiConsumer<Long, MessageMission> prevenir) {
    this.messages = messages;
    this.notifications = notifications;
    this.participationMission = participationMission;
    this.transaction = transaction;
    this.prevenir = prevenir;
  }

  public PageResultat<MessageMission> lire(
      Long utilisateurId, boolean commeClient, Long missionId, PageRequete page) {
    return transaction.executer(
        () -> {
          participer(utilisateurId, commeClient, missionId);
          return messages.trouverParMission(missionId, page);
        });
  }

  public MessageMission ecrire(
      Long utilisateurId, boolean commeClient, Long missionId, String contenu) {
    Ecrit ecrit =
        transaction.executer(
            () -> {
              Participation participation = participer(utilisateurId, commeClient, missionId);
              if (!participation.mission().estActive()) {
                throw new RegleMetierException(CONVERSATION_CLOSE);
              }
              MessageMission message =
                  MessageMission.ecrire(missionId, utilisateurId, contenu, Instant.now());
              return new Ecrit(messages.sauvegarder(message), participation.autreParticipant());
            });
    prevenir.accept(ecrit.destinataire(), ecrit.message());
    return ecrit.message();
  }

  /** Signaler son propre message est refuse (400) ; un message d'une autre mission est 404. */
  public MessageMission signaler(
      Long utilisateurId, boolean commeClient, Long missionId, Long messageId) {
    return transaction.executer(
        () -> {
          participer(utilisateurId, commeClient, missionId);
          MessageMission message = trouverDansMission(missionId, messageId);
          message.signaler(utilisateurId, Instant.now());
          return messages.sauvegarder(message);
        });
  }

  /**
   * Supprimer le message de l'autre est refuse (400). Permis aussi une fois la mission finie. Sa
   * notification disparait avec lui : elle ne renverrait plus a rien.
   */
  public MessageMission supprimer(
      Long utilisateurId, boolean commeClient, Long missionId, Long messageId) {
    return transaction.executer(
        () -> {
          participer(utilisateurId, commeClient, missionId);
          MessageMission message = trouverDansMission(missionId, messageId);
          message.supprimer(utilisateurId, Instant.now());
          notifications.supprimerParObjet(TypeNotification.NOUVEAU_MESSAGE, messageId);
          return messages.sauvegarder(message);
        });
  }

  private MessageMission trouverDansMission(Long missionId, Long messageId) {
    return messages
        .trouverParId(messageId)
        .filter(message -> message.getMissionId().equals(missionId))
        .orElseThrow(() -> new RessourceIntrouvableException("Message introuvable"));
  }

  private Participation participer(Long utilisateurId, boolean commeClient, Long missionId) {
    return commeClient
        ? participationMission.duClient(utilisateurId, missionId)
        : participationMission.deLArtisan(utilisateurId, missionId);
  }

  private record Ecrit(MessageMission message, Long destinataire) {}
}
