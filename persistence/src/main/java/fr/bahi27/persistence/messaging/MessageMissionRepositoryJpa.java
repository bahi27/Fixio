package fr.bahi27.persistence.messaging;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class MessageMissionRepositoryJpa implements MessageMissionRepository {

  private static final Sort RECENTS = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));
  private static final Sort PLUS_ANCIENS_SIGNALEMENTS =
      Sort.by(Sort.Order.asc("signaleLe"), Sort.Order.asc("id"));

  private final MessageMissionSpringData springData;

  public MessageMissionRepositoryJpa(MessageMissionSpringData springData) {
    this.springData = springData;
  }

  @Override
  public MessageMission sauvegarder(MessageMission message) {
    return versDomaine(springData.save(versEntite(message)));
  }

  @Override
  public Optional<MessageMission> trouverParId(Long id) {
    return springData.findById(id).map(MessageMissionRepositoryJpa::versDomaine);
  }

  @Override
  public List<MessageMission> trouverParIds(Collection<Long> ids) {
    return springData.findAllById(ids).stream()
        .map(MessageMissionRepositoryJpa::versDomaine)
        .toList();
  }

  @Override
  public PageResultat<MessageMission> trouverParMission(Long missionId, PageRequete page) {
    return versPage(springData.findByMissionId(missionId, pagination(page, RECENTS)));
  }

  @Override
  public PageResultat<MessageMission> trouverEnAttenteDeModeration(PageRequete page) {
    return versPage(
        springData.findBySignaleLeIsNotNullAndClasseLeIsNullAndMasqueLeIsNull(
            pagination(page, PLUS_ANCIENS_SIGNALEMENTS)));
  }

  @Override
  public List<MessageMission> trouverParAuteur(Long auteurId) {
    return springData.findByAuteurId(auteurId).stream()
        .map(MessageMissionRepositoryJpa::versDomaine)
        .toList();
  }

  private static PageRequest pagination(PageRequete page, Sort tri) {
    return PageRequest.of(page.numero(), page.taille(), tri);
  }

  private static PageResultat<MessageMission> versPage(Page<MessageMissionEntity> trouves) {
    return new PageResultat<>(
        trouves.getContent().stream().map(MessageMissionRepositoryJpa::versDomaine).toList(),
        trouves.getTotalElements());
  }

  private static MessageMission versDomaine(MessageMissionEntity e) {
    return new MessageMission(
        e.getId(),
        e.getMissionId(),
        e.getAuteurId(),
        e.getContenu(),
        e.getCreeLe(),
        e.getSignaleLe(),
        e.getClasseLe(),
        e.getMasqueLe(),
        e.getSupprimeLe());
  }

  private static MessageMissionEntity versEntite(MessageMission m) {
    return new MessageMissionEntity(
        m.getId(),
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
