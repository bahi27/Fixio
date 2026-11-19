package fr.bahi27.persistence.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "jeton")
public class JetonEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "utilisateur_id", nullable = false)
  private Long utilisateurId;

  @Column(nullable = false, unique = true)
  private String empreinte;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "expire_le", nullable = false)
  private Instant expireLe;

  @Column(name = "revoque_le")
  private Instant revoqueLe;

  protected JetonEntity() {
    // requis par JPA
  }

  public JetonEntity(
      Long id,
      Long utilisateurId,
      String empreinte,
      Instant creeLe,
      Instant expireLe,
      Instant revoqueLe) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.empreinte = empreinte;
    this.creeLe = creeLe;
    this.expireLe = expireLe;
    this.revoqueLe = revoqueLe;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getEmpreinte() {
    return empreinte;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getExpireLe() {
    return expireLe;
  }

  public Instant getRevoqueLe() {
    return revoqueLe;
  }
}
