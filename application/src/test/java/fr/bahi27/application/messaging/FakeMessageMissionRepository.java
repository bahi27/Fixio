package fr.bahi27.application.messaging;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Messages en memoire. */
public class FakeMessageMissionRepository implements MessageMissionRepository {

  private final List<MessageMission> messages = new ArrayList<>();
  private long prochainId = 1;

  @Override
  public MessageMission sauvegarder(MessageMission message) {
    Long id = message.getId() == null ? prochainId++ : message.getId();
    messages.removeIf(m -> m.getId().equals(id));
    MessageMission copie = copie(message, id);
    messages.add(copie);
    return copie;
  }

  @Override
  public Optional<MessageMission> trouverParId(Long id) {
    return messages.stream().filter(m -> m.getId().equals(id)).map(m -> copie(m, id)).findFirst();
  }

  @Override
  public PageResultat<MessageMission> trouverParMission(Long missionId, PageRequete page) {
    List<MessageMission> trouves =
        messages.stream()
            .filter(m -> m.getMissionId().equals(missionId))
            .sorted(Comparator.comparing(MessageMission::getId).reversed())
            .toList();
    return morceau(trouves, page);
  }

  @Override
  public PageResultat<MessageMission> trouverEnAttenteDeModeration(PageRequete page) {
    return morceau(
        messages.stream().filter(MessageMission::estEnAttenteDeModeration).toList(), page);
  }

  @Override
  public List<MessageMission> trouverParAuteur(Long auteurId) {
    return messages.stream().filter(m -> m.getAuteurId().equals(auteurId)).toList();
  }

  private static PageResultat<MessageMission> morceau(
      List<MessageMission> trouves, PageRequete page) {
    return new PageResultat<>(
        trouves.stream().skip((long) page.numero() * page.taille()).limit(page.taille()).toList(),
        trouves.size());
  }

  private static MessageMission copie(MessageMission m, Long id) {
    return new MessageMission(
        id,
        m.getMissionId(),
        m.getAuteurId(),
        m.getContenu(),
        m.getCreeLe(),
        m.getSignaleLe(),
        m.getClasseLe(),
        m.getMasqueLe(),
        m.getSupprimeLe());
  }
}
