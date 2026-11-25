package fr.bahi27.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "categorie_metier")
public class CategorieMetierEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nom;

  private String description;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  protected CategorieMetierEntity() {
    // requis par JPA
  }

  public CategorieMetierEntity(
      Long id, String nom, String description, Instant creeLe, Instant modifieLe) {
    this.id = id;
    this.nom = nom;
    this.description = description;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public Long getId() {
    return id;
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
}
