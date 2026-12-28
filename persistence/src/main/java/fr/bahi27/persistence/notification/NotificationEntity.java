package fr.bahi27.persistence.notification;

import fr.bahi27.domain.notification.TypeNotification;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notification")
public class NotificationEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "utilisateur_id", nullable = false)
  private Long utilisateurId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private TypeNotification type;

  @Column(name = "cible_id", nullable = false)
  private Long cibleId;

  @Column(name = "objet_id")
  private Long objetId;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "lue_le")
  private Instant lueLe;

  protected NotificationEntity() {
    // requis par JPA
  }

  public NotificationEntity(
      Long id,
      Long utilisateurId,
      TypeNotification type,
      Long cibleId,
      Long objetId,
      Instant creeLe,
      Instant lueLe) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.type = type;
    this.cibleId = cibleId;
    this.objetId = objetId;
    this.creeLe = creeLe;
    this.lueLe = lueLe;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public TypeNotification getType() {
    return type;
  }

  public Long getCibleId() {
    return cibleId;
  }

  public Long getObjetId() {
    return objetId;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getLueLe() {
    return lueLe;
  }
}
