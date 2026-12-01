package fr.bahi27.persistence.request;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "offre")
public class OffreEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "demande_id", nullable = false)
  private Long demandeId;

  @Column(name = "artisan_id", nullable = false)
  private Long artisanId;

  @Column(name = "prix_propose_centimes", nullable = false)
  private Long prixProposeCentimes;

  private String description;

  @Column(name = "duree_estimee_heures", nullable = false)
  private Double dureeEstimeeHeures;

  @Column(name = "date_expiration", nullable = false)
  private Instant dateExpiration;

  @Column(nullable = false)
  private String statut;

  /** Verrouillage optimiste : accepter, retirer et expirer ne peuvent pas se croiser. */
  @Version
  @Column(nullable = false)
  private Long version;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  protected OffreEntity() {
    // requis par JPA
  }

  public OffreEntity(
      Long id,
      Long demandeId,
      Long artisanId,
      Long prixProposeCentimes,
      String description,
      Double dureeEstimeeHeures,
      Instant dateExpiration,
      String statut,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.demandeId = demandeId;
    this.artisanId = artisanId;
    this.creeLe = creeLe;
    this.prixProposeCentimes = prixProposeCentimes;
    this.description = description;
    this.dureeEstimeeHeures = dureeEstimeeHeures;
    this.dateExpiration = dateExpiration;
    this.statut = statut;
    this.modifieLe = modifieLe;
  }

  /** Copie l'etat modifiable sans toucher a l'identifiant ni a la version lue. */
  void copierDepuis(OffreEntity source) {
    this.prixProposeCentimes = source.prixProposeCentimes;
    this.description = source.description;
    this.dureeEstimeeHeures = source.dureeEstimeeHeures;
    this.dateExpiration = source.dateExpiration;
    this.statut = source.statut;
    this.modifieLe = source.modifieLe;
  }

  public Long getId() {
    return id;
  }

  public Long getDemandeId() {
    return demandeId;
  }

  public Long getArtisanId() {
    return artisanId;
  }

  public Long getPrixProposeCentimes() {
    return prixProposeCentimes;
  }

  public String getDescription() {
    return description;
  }

  public Double getDureeEstimeeHeures() {
    return dureeEstimeeHeures;
  }

  public Instant getDateExpiration() {
    return dateExpiration;
  }

  public String getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
