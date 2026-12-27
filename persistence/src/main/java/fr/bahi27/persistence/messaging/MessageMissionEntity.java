package fr.bahi27.persistence.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "message_mission")
public class MessageMissionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "mission_id", nullable = false)
  private Long missionId;

  @Column(name = "auteur_id", nullable = false)
  private Long auteurId;

  @Column(nullable = false, length = 1000)
  private String contenu;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "signale_le")
  private Instant signaleLe;

  @Column(name = "classe_le")
  private Instant classeLe;

  @Column(name = "masque_le")
  private Instant masqueLe;

  @Column(name = "supprime_le")
  private Instant supprimeLe;

  protected MessageMissionEntity() {
    // requis par JPA
  }

  public MessageMissionEntity(
      Long id,
      Long missionId,
      Long auteurId,
      String contenu,
      Instant creeLe,
      Instant signaleLe,
      Instant classeLe,
      Instant masqueLe,
      Instant supprimeLe) {
    this.id = id;
    this.missionId = missionId;
    this.auteurId = auteurId;
    this.contenu = contenu;
    this.creeLe = creeLe;
    this.signaleLe = signaleLe;
    this.classeLe = classeLe;
    this.masqueLe = masqueLe;
    this.supprimeLe = supprimeLe;
  }

  public Long getId() {
    return id;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getAuteurId() {
    return auteurId;
  }

  public String getContenu() {
    return contenu;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getSignaleLe() {
    return signaleLe;
  }

  public Instant getClasseLe() {
    return classeLe;
  }

  public Instant getMasqueLe() {
    return masqueLe;
  }

  public Instant getSupprimeLe() {
    return supprimeLe;
  }
}
