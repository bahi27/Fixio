package fr.bahi27.persistence.notification;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class NotificationRepositoryJpa implements NotificationRepository {

  private static final Sort RECENTES = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final NotificationSpringData springData;

  public NotificationRepositoryJpa(NotificationSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Notification sauvegarder(Notification notification) {
    return versDomaine(springData.save(versEntite(notification)));
  }

  @Override
  public Optional<Notification> trouverParId(Long id) {
    return springData.findById(id).map(NotificationRepositoryJpa::versDomaine);
  }

  @Override
  public PageResultat<Notification> trouverParUtilisateur(Long utilisateurId, PageRequete page) {
    Page<NotificationEntity> trouvees =
        springData.findByUtilisateurId(
            utilisateurId, PageRequest.of(page.numero(), page.taille(), RECENTES));
    return new PageResultat<>(
        trouvees.getContent().stream().map(NotificationRepositoryJpa::versDomaine).toList(),
        trouvees.getTotalElements());
  }

  @Override
  public long compterNonLues(Long utilisateurId) {
    return springData.countByUtilisateurIdAndLueLeIsNull(utilisateurId);
  }

  @Override
  public boolean existeNonLue(Long utilisateurId, TypeNotification type, Long cibleId) {
    return springData.existsByUtilisateurIdAndTypeAndCibleIdAndLueLeIsNull(
        utilisateurId, type, cibleId);
  }

  @Override
  @Transactional
  public void marquerToutesLues(Long utilisateurId, Instant maintenant) {
    springData.marquerToutesLues(utilisateurId, maintenant);
  }

  @Override
  @Transactional
  public void supprimerParObjet(TypeNotification type, Long objetId) {
    springData.supprimerParObjet(type, objetId);
  }

  @Override
  @Transactional
  public void supprimerParUtilisateur(Long utilisateurId) {
    springData.supprimerParUtilisateur(utilisateurId);
  }

  private static Notification versDomaine(NotificationEntity e) {
    return new Notification(
        e.getId(),
        e.getUtilisateurId(),
        e.getType(),
        e.getCibleId(),
        e.getObjetId(),
        e.getCreeLe(),
        e.getLueLe());
  }

  private static NotificationEntity versEntite(Notification n) {
    return new NotificationEntity(
        n.getId(),
        n.getUtilisateurId(),
        n.getType(),
        n.getCibleId(),
        n.getObjetId(),
        n.getCreeLe(),
        n.getLueLe());
  }
}
