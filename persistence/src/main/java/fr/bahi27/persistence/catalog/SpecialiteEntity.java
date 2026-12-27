package fr.bahi27.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "specialite")
public class SpecialiteEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "categorie_id", nullable = false)
  private Long categorieId;

  @Column(nullable = false)
  private String nom;

  private String description;

  @Column(nullable = false)
  private boolean generale;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  protected SpecialiteEntity() {
    // requis par JPA
  }

  public SpecialiteEntity(
      Long id,
      Long categorieId,
      String nom,
      String description,
      boolean generale,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.categorieId = categorieId;
    this.nom = nom;
    this.description = description;
    this.generale = generale;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public Long getId() {
    return id;
  }

  public Long getCategorieId() {
    return categorieId;
  }

  public String getNom() {
    return nom;
  }

  public String getDescription() {
    return description;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public boolean isGenerale() {
    return generale;
  }
}
