package fr.bahi27.web.messaging;

import fr.bahi27.domain.messaging.MessageMission;
import java.time.Instant;

/**
 * Message vu par un participant, y compris par l'autre que son auteur : ni nom, ni identifiant de
 * compte. Le texte d'un message masque ou supprime n'est pas envoye. Un test verrouille cette
 * liste.
 *
 * @param signaleParMoi vrai si la personne qui lit a signale ce message de l'autre ; jamais vrai
 *     sur ses propres messages, pour ne pas reveler un signalement
 */
public record MessageReponse(
    Long id,
    boolean deMoi,
    String contenu,
    Instant creeLe,
    boolean masque,
    boolean signaleParMoi,
    boolean supprime) {

  public static MessageReponse pour(Long lecteurId, MessageMission message) {
    boolean deMoi = message.getAuteurId().equals(lecteurId);
    return new MessageReponse(
        message.getId(),
        deMoi,
        message.estMasque() || message.estSupprime() ? null : message.getContenu(),
        message.getCreeLe(),
        message.estMasque(),
        !deMoi && message.getSignaleLe() != null,
        message.estSupprime());
  }
}
