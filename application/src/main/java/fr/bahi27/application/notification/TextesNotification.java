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
      case NOUVELLE_OFFRE -> "Nouvelle offre sur votre demande";
      case OFFRE_ACCEPTEE -> "Votre offre a ete acceptee";
      case NOUVEAU_MESSAGE -> "Nouveau message sur votre mission";
      case MISSION_PLANIFIEE -> "Date d'intervention fixee";
      case MISSION_DEMARREE -> "Intervention commencee";
      case MISSION_TERMINEE -> "Intervention terminee";
      case MISSION_ANNULEE -> "Mission annulee";
      case NOUVEL_AVIS -> "Nouvel avis sur votre travail";
    };
  }

  static String phrase(TypeNotification type, Long cibleId) {
    return switch (type) {
      case NOUVELLE_OFFRE -> "Un artisan a fait une offre sur votre demande n° " + cibleId + ".";
      case OFFRE_ACCEPTEE ->
          "Un client a accepte votre offre : la mission n° " + cibleId + " est creee.";
      case NOUVEAU_MESSAGE -> "Vous avez recu un message sur la mission n° " + cibleId + ".";
      case MISSION_PLANIFIEE -> "La date de la mission n° " + cibleId + " est fixee ou modifiee.";
      case MISSION_DEMARREE -> "L'intervention de la mission n° " + cibleId + " a commence.";
      case MISSION_TERMINEE -> "L'intervention de la mission n° " + cibleId + " est terminee.";
      case MISSION_ANNULEE -> "La mission n° " + cibleId + " est annulee.";
      case NOUVEL_AVIS -> "Un client a donne son avis sur votre travail.";
    };
  }

  static String lien(LiensApplication liens, TypeNotification type, Long cibleId, Role role) {
    return switch (type) {
      case NOUVELLE_OFFRE -> liens.demandeClient(cibleId);
      case NOUVEL_AVIS -> liens.profilArtisan();
      default ->
          role == Role.ARTISAN ? liens.missionArtisan(cibleId) : liens.missionClient(cibleId);
    };
  }
}
