package fr.bahi27.application.notification;

import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.Role;

/**
 * Sujet, phrase et lien des emails de notification. Aucun nom ni coordonnee : seulement le numero
 * de la demande ou de la mission, et le lien vers la page.
 */
final class TextesNotification {

  private TextesNotification() {}

  static String sujet(TypeNotification type) {
    return switch (type) {
      case NOUVELLE_DEMANDE -> "Nouvelle demande dans votre ville";
      case NOUVELLE_OFFRE -> "Nouvelle offre sur votre demande";
      case OFFRE_ACCEPTEE -> "Votre offre a été acceptée";
      case NOUVEAU_MESSAGE -> "Nouveau message sur votre mission";
      case MISSION_PLANIFIEE -> "Date d'intervention fixée";
      case MISSION_DEMARREE -> "Intervention commencée";
      case MISSION_TERMINEE -> "Intervention terminée";
      case MISSION_ANNULEE -> "Mission annulée";
      case NOUVEL_AVIS -> "Nouvel avis sur votre travail";
    };
  }

  static String phrase(TypeNotification type, Long cibleId) {
    return switch (type) {
      case NOUVELLE_DEMANDE -> "Un client de votre ville cherche un artisan de votre métier.";
      case NOUVELLE_OFFRE -> "Un artisan a fait une offre sur votre demande n° " + cibleId + ".";
      case OFFRE_ACCEPTEE ->
          "Un client a accepté votre offre : la mission n° " + cibleId + " est créée.";
      case NOUVEAU_MESSAGE -> "Vous avez reçu un message sur la mission n° " + cibleId + ".";
      case MISSION_PLANIFIEE -> "La date de la mission n° " + cibleId + " est fixée ou modifiée.";
      case MISSION_DEMARREE -> "L'intervention de la mission n° " + cibleId + " a commencé.";
      case MISSION_TERMINEE -> "L'intervention de la mission n° " + cibleId + " est terminée.";
      case MISSION_ANNULEE -> "La mission n° " + cibleId + " est annulée.";
      case NOUVEL_AVIS -> "Un client a donné son avis sur votre travail.";
    };
  }

  static String lien(LiensApplication liens, TypeNotification type, Long cibleId, Role role) {
    return switch (type) {
      case NOUVELLE_DEMANDE -> liens.demandeArtisan(cibleId);
      case NOUVELLE_OFFRE -> liens.demandeClient(cibleId);
      case NOUVEL_AVIS -> liens.profilArtisan();
      default ->
          role == Role.ARTISAN ? liens.missionArtisan(cibleId) : liens.missionClient(cibleId);
    };
  }
}
