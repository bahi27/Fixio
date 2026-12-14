package fr.bahi27.persistence.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "avis")
public class AvisEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "mission_id", nullable = false, unique = true)
  private Long missionId;

  @Column(name = "profil_artisan_id", nullable = false)
  private Long profilArtisanId;

  @Column(name = "client_id", nullable = false)
  private Long clientId;

  @Column(nullable = false)
  private short note;

  @Column(length = 500)
  private String commentaire;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "masque_le")
  private Instant masqueLe;

  protected AvisEntity() {
    // requis par JPA
  }

  public AvisEntity(
      Long id,
      Long missionId,
      Long profilArtisanId,
      Long clientId,
      short note,
      String commentaire,
      Instant creeLe,
      Instant masqueLe) {
    this.id = id;
    this.missionId = missionId;
    this.profilArtisanId = profilArtisanId;
    this.clientId = clientId;
    this.note = note;
    this.commentaire = commentaire;
    this.creeLe = creeLe;
    this.masqueLe = masqueLe;
  }

  public Long getId() {
    return id;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public Long getClientId() {
    return clientId;
  }

  public short getNote() {
    return note;
  }

  public String getCommentaire() {
    return commentaire;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getMasqueLe() {
    return masqueLe;
  }
}
