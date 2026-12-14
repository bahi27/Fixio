package fr.bahi27.domain.messaging;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;

/** Port de persistance des messages d'une mission. */
public interface MessageMissionRepository {

  MessageMission sauvegarder(MessageMission message);

  Optional<MessageMission> trouverParId(Long id);

  /** Messages d'une mission, les plus recents d'abord. */
  PageResultat<MessageMission> trouverParMission(Long missionId, PageRequete page);

  /** Messages signales, ni masques ni classes, les plus anciens signalements d'abord. */
  PageResultat<MessageMission> trouverEnAttenteDeModeration(PageRequete page);

  /** Messages ecrits par un utilisateur : export et suppression de son compte. */
  List<MessageMission> trouverParAuteur(Long auteurId);
}
