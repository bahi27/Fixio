package fr.bahi27.application.messaging;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import java.time.Instant;
import java.util.function.BiConsumer;

/** ADMIN : messages signales a examiner, masquage ou classement sans suite, journalises. */
public class ModerationMessagesService {

  private final MessageMissionRepository messages;
  private final Audit audit;
  private final Transaction transaction;

  public ModerationMessagesService(
      MessageMissionRepository messages, Audit audit, Transaction transaction) {
    this.messages = messages;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<MessageMission> listerSignales(PageRequete page) {
    return transaction.executer(() -> messages.trouverEnAttenteDeModeration(page));
  }

  /** Masquer un message deja masque ne change rien et ne journalise pas une seconde fois. */
  public MessageMission masquer(Acteur administrateur, Long messageId) {
    return decider(administrateur, messageId, ActionAudit.MESSAGE_MASQUE, MessageMission::masquer);
  }

  /** Classer un message qui n'attend aucune moderation est refuse (400). */
  public MessageMission classer(Acteur administrateur, Long messageId) {
    return decider(
        administrateur, messageId, ActionAudit.SIGNALEMENT_CLASSE, MessageMission::classer);
  }

  private MessageMission decider(
      Acteur administrateur,
      Long messageId,
      ActionAudit action,
      BiConsumer<MessageMission, Instant> decision) {
    return transaction.executer(
        () -> {
          MessageMission message =
              messages
                  .trouverParId(messageId)
                  .orElseThrow(() -> new RessourceIntrouvableException("Message introuvable"));
          if (action == ActionAudit.MESSAGE_MASQUE && message.estMasque()) {
            return message;
          }
          Instant maintenant = Instant.now();
          decision.accept(message, maintenant);
          MessageMission enregistre = messages.sauvegarder(message);
          audit.enregistrer(
              EvenementAudit.nouveau(administrateur, action, messageId, null, maintenant));
          return enregistre;
        });
  }
}
