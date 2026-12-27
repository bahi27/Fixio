package fr.bahi27.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "artisan_specialite")
public class ArtisanSpecialiteEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "profil_artisan_id", nullable = false)
  private Long profilArtisanId;

  @Column(name = "specialite_id", nullable = false)
  private Long specialiteId;

  @Column(name = "tarif_horaire_indicatif_centimes", nullable = false)
  private long tarifHoraireIndicatifCentimes;

  @Column(name = "annees_experience", nullable = false)
  private int anneesExperience;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  @Column(name = "precision_metier", length = 100)
  private String precisionMetier;

  protected ArtisanSpecialiteEntity() {
    // requis par JPA
  }

  public ArtisanSpecialiteEntity(
      Long id,
      Long profilArtisanId,
      Long specialiteId,
      long tarifHoraireIndicatifCentimes,
      int anneesExperience,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.profilArtisanId = profilArtisanId;
    this.specialiteId = specialiteId;
    this.tarifHoraireIndicatifCentimes = tarifHoraireIndicatifCentimes;
    this.anneesExperience = anneesExperience;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public Long getId() {
    return id;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public Long getSpecialiteId() {
    return specialiteId;
  }

  public long getTarifHoraireIndicatifCentimes() {
    return tarifHoraireIndicatifCentimes;
  }

  public int getAnneesExperience() {
    return anneesExperience;
  }

  void definirPrecisionMetier(String precisionMetier) {
    this.precisionMetier = precisionMetier;
  }

  public String getPrecisionMetier() {
    return precisionMetier;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
