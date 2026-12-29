package fr.bahi27.application.notification;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Complete une page de notifications. Les messages, missions, offres, demandes et artisans cites
 * sont lus une fois pour toute la page, jamais une fois par ligne. Rien n'est copie dans la
 * notification : un message supprime ou masque n'est plus montre, et l'artisan ne voit jamais le
 * prenom du client dans une liste.
 */
public class DetailsNotifications {

  private final MessageMissionRepository messages;
  private final MissionRepository missions;
  private final OffreRepository offres;
  private final DemandeRepository demandes;
  private final ProfilArtisanRepository profils;

  public DetailsNotifications(
      MessageMissionRepository messages,
      MissionRepository missions,
      OffreRepository offres,
      DemandeRepository demandes,
      ProfilArtisanRepository profils) {
    this.messages = messages;
    this.missions = missions;
    this.offres = offres;
    this.demandes = demandes;
    this.profils = profils;
  }

  public List<NotificationLue> detailler(Long lecteurId, List<Notification> liste) {
    LectureNotification lecture = lireLesObjets(lecteurId, liste);
    return liste.stream().map(lecture::lire).flatMap(Optional::stream).toList();
  }

  private LectureNotification lireLesObjets(Long lecteurId, List<Notification> liste) {
    Map<Long, MessageMission> lesMessages =
        parId(messages.trouverParIds(objets(liste)), MessageMission::getId);
    Map<Long, Mission> lesMissions =
        parId(missions.trouverParIds(missionsCitees(liste, lesMessages)), Mission::getId);
    Map<Long, Offre> lesOffres =
        parId(offres.trouverParIds(offresCitees(liste, lesMissions)), Offre::getId);
    List<Long> artisanIds = lesOffres.values().stream().map(Offre::getArtisanId).toList();
    return new LectureNotification(
        lecteurId,
        lesMessages,
        lesMissions,
        lesOffres,
        parId(demandes.trouverParIds(demandesCitees(liste, lesOffres)), Demande::getId),
        parId(profils.trouverParIds(artisanIds), ProfilArtisan::getId));
  }

  private static List<Long> objets(List<Notification> liste) {
    return liste.stream()
        .filter(n -> n.getType() != TypeNotification.NOUVELLE_OFFRE && n.getObjetId() != null)
        .map(Notification::getObjetId)
        .toList();
  }

  private static List<Long> missionsCitees(
      List<Notification> liste, Map<Long, MessageMission> lesMessages) {
    Stream<Long> cibles =
        liste.stream().filter(DetailsNotifications::viseUneMission).map(Notification::getCibleId);
    Stream<Long> desMessages = lesMessages.values().stream().map(MessageMission::getMissionId);
    return Stream.concat(cibles, desMessages).distinct().toList();
  }

  private static List<Long> offresCitees(List<Notification> liste, Map<Long, Mission> lesMissions) {
    Stream<Long> recues =
        liste.stream()
            .filter(n -> n.getType() == TypeNotification.NOUVELLE_OFFRE && n.getObjetId() != null)
            .map(Notification::getObjetId);
    Stream<Long> desMissions = lesMissions.values().stream().map(Mission::getOffreId);
    return Stream.concat(recues, desMissions).distinct().toList();
  }

  private static List<Long> demandesCitees(List<Notification> liste, Map<Long, Offre> lesOffres) {
    Stream<Long> publiees =
        liste.stream()
            .filter(n -> n.getType() == TypeNotification.NOUVELLE_DEMANDE)
            .map(Notification::getCibleId);
    Stream<Long> desOffres = lesOffres.values().stream().map(Offre::getDemandeId);
    return Stream.concat(publiees, desOffres).distinct().toList();
  }

  /** Les autres types visent une demande (nouvelle demande, nouvelle offre) ou un avis. */
  private static boolean viseUneMission(Notification notification) {
    return notification.getType() != TypeNotification.NOUVELLE_DEMANDE
        && notification.getType() != TypeNotification.NOUVELLE_OFFRE
        && notification.getType() != TypeNotification.NOUVEL_AVIS;
  }

  private static <T> Map<Long, T> parId(Collection<T> elements, Function<T, Long> identifiant) {
    return elements.stream()
        .collect(Collectors.toMap(identifiant, Function.identity(), (premier, second) -> premier));
  }
}
