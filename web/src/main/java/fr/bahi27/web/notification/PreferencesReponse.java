package fr.bahi27.web.notification;

import fr.bahi27.domain.notification.PreferencesNotification;

/** Emails choisis par categorie. */
public record PreferencesReponse(boolean offres, boolean messages, boolean missions) {

  public static PreferencesReponse depuis(PreferencesNotification preferences) {
    return new PreferencesReponse(
        preferences.isCourrielOffres(),
        preferences.isCourrielMessages(),
        preferences.isCourrielMissions());
  }
}
