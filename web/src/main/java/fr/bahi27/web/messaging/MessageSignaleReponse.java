package fr.bahi27.web.messaging;

import fr.bahi27.domain.messaging.MessageMission;
import java.time.Instant;

/** Message signale, vu par l'ADMIN pour la moderation. */
public record MessageSignaleReponse(
    Long id,
    Long missionId,
    Long auteurId,
    String contenu,
    Instant creeLe,
    Instant signaleLe,
    boolean masque) {

  public static MessageSignaleReponse depuis(MessageMission message) {
    return new MessageSignaleReponse(
        message.getId(),
        message.getMissionId(),
        message.getAuteurId(),
        message.getContenu(),
        message.getCreeLe(),
        message.getSignaleLe(),
        message.estMasque());
  }
}
