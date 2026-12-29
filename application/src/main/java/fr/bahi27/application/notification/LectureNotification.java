package fr.bahi27.application.notification;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Ce que le lecteur a le droit de voir d'une notification, a partir des donnees deja lues. */
record LectureNotification(
    Long lecteurId,
    Map<Long, MessageMission> messages,
    Map<Long, Mission> missions,
    Map<Long, Offre> offres,
    Map<Long, Demande> demandes,
    Map<Long, ProfilArtisan> profils) {

  static final int EXTRAIT_MAX = 80;

  Optional<NotificationLue> lire(Notification notification) {
    return switch (notification.getType()) {
      case NOUVELLE_DEMANDE -> Optional.of(demande(notification));
      case NOUVELLE_OFFRE -> Optional.of(offre(notification));
      case NOUVEAU_MESSAGE -> message(notification);
      case NOUVEL_AVIS -> Optional.of(NotificationLue.seule(notification));
      default -> Optional.of(mission(notification, notification.getCibleId()));
    };
  }

  /** Le titre, tant que la demande est ouverte aux artisans. */
  private NotificationLue demande(Notification notification) {
    Demande demande = demandes.get(notification.getCibleId());
    return demande != null && demande.peutRecevoirOffre()
        ? new NotificationLue(notification, null, null, demande.getTitre(), null, null)
        : NotificationLue.seule(notification);
  }

  /** Le client voit l'artisan et le prix de l'offre recue sur sa propre demande. */
  private NotificationLue offre(Notification notification) {
    Offre offre = cherche(offres, notification.getObjetId());
    Demande demande = offre == null ? null : demandes.get(offre.getDemandeId());
    if (demande == null
        || !demande.getId().equals(notification.getCibleId())
        || !demande.getClientId().equals(lecteurId)) {
      return NotificationLue.seule(notification);
    }
    String nom = nomArtisan(offre);
    Long prix = offre.getPrixProposeCentimes();
    return new NotificationLue(notification, nom, prix, demande.getTitre(), null, null);
  }

  /** Un message supprime, masque ou hors de la mission du lecteur n'apparait pas. */
  private Optional<NotificationLue> message(Notification notification) {
    if (notification.getObjetId() == null) {
      return Optional.of(mission(notification, notification.getCibleId()));
    }
    MessageMission message = messages.get(notification.getObjetId());
    if (message == null || message.estSupprime() || message.estMasque()) {
      return Optional.empty();
    }
    NotificationLue mission = mission(notification, message.getMissionId());
    boolean lisible = mission.titre() != null && !message.getAuteurId().equals(lecteurId);
    return lisible && message.getMissionId().equals(notification.getCibleId())
        ? Optional.of(avecExtrait(mission, message.getContenu()))
        : Optional.empty();
  }

  /**
   * Le titre de la demande pour les deux participants ; le nom de l'artisan pour le client
   * seulement : le prenom du client n'apparait jamais dans une liste.
   */
  private NotificationLue mission(Notification notification, Long missionId) {
    Mission mission = cherche(missions, missionId);
    Offre offre = mission == null ? null : offres.get(mission.getOffreId());
    Demande demande = offre == null ? null : demandes.get(offre.getDemandeId());
    if (demande == null) {
      return NotificationLue.seule(notification);
    }
    boolean client = demande.getClientId().equals(lecteurId);
    if (!client && !estSonArtisan(offre)) {
      return NotificationLue.seule(notification);
    }
    String nom = client ? nomArtisan(offre) : null;
    Instant date = rendezVous(notification, mission);
    return new NotificationLue(notification, nom, null, demande.getTitre(), null, date);
  }

  private boolean estSonArtisan(Offre offre) {
    ProfilArtisan artisan = profils.get(offre.getArtisanId());
    return artisan != null && artisan.getUtilisateurId().equals(lecteurId);
  }

  private static Instant rendezVous(Notification notification, Mission mission) {
    return notification.getType() == TypeNotification.MISSION_PLANIFIEE
        ? mission.getDatePlanifiee()
        : null;
  }

  private String nomArtisan(Offre offre) {
    ProfilArtisan artisan = profils.get(offre.getArtisanId());
    return artisan == null ? null : artisan.getNomAffichage();
  }

  private static NotificationLue avecExtrait(NotificationLue lue, String contenu) {
    String extrait =
        contenu.length() <= EXTRAIT_MAX ? contenu : contenu.substring(0, EXTRAIT_MAX).strip() + "…";
    return new NotificationLue(lue.notification(), lue.nom(), null, lue.titre(), extrait, null);
  }

  private static <T> T cherche(Map<Long, T> elements, Long id) {
    return id == null ? null : elements.get(id);
  }
}
