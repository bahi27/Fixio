package fr.bahi27.persistence.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "preference_notification")
public class PreferenceNotificationEntity {

  @Id
  @Column(name = "utilisateur_id")
  private Long utilisateurId;

  @Column(name = "courriel_offres", nullable = false)
  private boolean courrielOffres;

  @Column(name = "courriel_messages", nullable = false)
  private boolean courrielMessages;

  @Column(name = "courriel_missions", nullable = false)
  private boolean courrielMissions;

  @Column(name = "modifie_le")
  private Instant modifieLe;

  protected PreferenceNotificationEntity() {
    // requis par JPA
  }

  public PreferenceNotificationEntity(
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
