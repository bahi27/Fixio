package fr.bahi27.application.notification;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Notifications en memoire. */
public class FakeNotificationRepository implements NotificationRepository {

  private final List<Notification> notifications = new ArrayList<>();
  private long prochainId = 1;

  @Override
  public Notification sauvegarder(Notification notification) {
    Long id = notification.getId() == null ? prochainId++ : notification.getId();
    notifications.removeIf(n -> n.getId().equals(id));
    Notification copie = copie(notification, id);
    notifications.add(copie);
    return copie;
  }

  @Override
  public Optional<Notification> trouverParId(Long id) {
    return notifications.stream()
        .filter(n -> n.getId().equals(id))
        .map(n -> copie(n, id))
        .findFirst();
  }

  @Override
  public PageResultat<Notification> trouverParUtilisateur(Long utilisateurId, PageRequete page) {
    List<Notification> siennes = pour(utilisateurId);
    return new PageResultat<>(
        siennes.stream().skip((long) page.numero() * page.taille()).limit(page.taille()).toList(),
        siennes.size());
  }

  @Override
  public long compterNonLues(Long utilisateurId) {
    return pour(utilisateurId).stream().filter(n -> !n.estLue()).count();
  }

  @Override
  public boolean existeNonLue(Long utilisateurId, TypeNotification type, Long cibleId) {
    return pour(utilisateurId).stream()
        .anyMatch(n -> !n.estLue() && n.getType() == type && n.getCibleId().equals(cibleId));
  }

  @Override
  public void marquerToutesLues(Long utilisateurId, Instant maintenant) {
    pour(utilisateurId).forEach(n -> n.marquerLue(maintenant));
  }

  @Override
  public void supprimerParObjet(TypeNotification type, Long objetId) {
    notifications.removeIf(n -> n.getType() == type && objetId.equals(n.getObjetId()));
  }

  @Override
  public void supprimerParUtilisateur(Long utilisateurId) {
    notifications.removeIf(n -> n.getUtilisateurId().equals(utilisateurId));
  }

  /** Toutes les notifications d'un compte, les plus recentes d'abord. */
  public List<Notification> pour(Long utilisateurId) {
    return notifications.stream()
        .filter(n -> n.getUtilisateurId().equals(utilisateurId))
        .sorted(Comparator.comparing(Notification::getId).reversed())
        .toList();
  }

  private static Notification copie(Notification n, Long id) {
    return new Notification(
        id,
        n.getUtilisateurId(),
        n.getType(),
        n.getCibleId(),
        n.getObjetId(),
        n.getCreeLe(),
        n.getLueLe());
  }
}
