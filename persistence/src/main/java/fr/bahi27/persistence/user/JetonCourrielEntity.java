package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.UsageJeton;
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
@Table(name = "jeton_courriel")
public class JetonCourrielEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "utilisateur_id", nullable = false)
  private Long utilisateurId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private UsageJeton usage;

  @Column(nullable = false, unique = true)
  private String empreinte;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "expire_le", nullable = false)
  private Instant expireLe;

  @Column(name = "utilise_le")
  private Instant utiliseLe;

  @Column(name = "email_cible")
  private String emailCible;

  protected JetonCourrielEntity() {
    // requis par JPA
  }

  public JetonCourrielEntity(
      Long id,
      Long utilisateurId,
      UsageJeton usage,
      String empreinte,
      Instant creeLe,
      Instant expireLe,
      Instant utiliseLe,
      String emailCible) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.usage = usage;
    this.empreinte = empreinte;
    this.creeLe = creeLe;
    this.expireLe = expireLe;
    this.utiliseLe = utiliseLe;
    this.emailCible = emailCible;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public UsageJeton getUsage() {
    return usage;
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

  public Instant getUtiliseLe() {
    return utiliseLe;
  }

  public String getEmailCible() {
    return emailCible;
  }
}
