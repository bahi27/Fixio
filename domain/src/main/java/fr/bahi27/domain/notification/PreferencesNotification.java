package fr.bahi27.domain.notification;

import java.time.Instant;

/**
 * Choix d'un utilisateur : recevoir ou non un email pour chaque categorie. Sans choix enregistre,
 * tout est active. La notification dans l'interface est toujours creee.
 */
public class PreferencesNotification {

  private final Long utilisateurId;
  private boolean courrielOffres;
  private boolean courrielMessages;
  private boolean courrielMissions;
  private Instant modifieLe;

  public static PreferencesNotification parDefaut(Long utilisateurId) {
    return new PreferencesNotification(utilisateurId, true, true, true, null);
  }

  public PreferencesNotification(
      Long utilisateurId,
      boolean courrielOffres,
      boolean courrielMessages,
      boolean courrielMissions,
      Instant modifieLe) {
    this.utilisateurId = utilisateurId;
    this.courrielOffres = courrielOffres;
    this.courrielMessages = courrielMessages;
    this.courrielMissions = courrielMissions;
    this.modifieLe = modifieLe;
  }

  public void choisir(boolean offres, boolean messages, boolean missions, Instant maintenant) {
    courrielOffres = offres;
    courrielMessages = messages;
    courrielMissions = missions;
    modifieLe = maintenant;
  }

  public boolean accepteCourriel(CategorieNotification categorie) {
    return switch (categorie) {
      case OFFRES -> courrielOffres;
      case MESSAGES -> courrielMessages;
      case MISSIONS -> courrielMissions;
    };
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public boolean isCourrielOffres() {
    return courrielOffres;
  }

  public boolean isCourrielMessages() {
    return courrielMessages;
  }

  public boolean isCourrielMissions() {
    return courrielMissions;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
