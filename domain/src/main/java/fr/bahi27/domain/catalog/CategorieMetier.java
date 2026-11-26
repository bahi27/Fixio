package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

public class CategorieMetier {

  private final Long id;
  private String nom;
  private String description;
  private final Instant creeLe;
  private Instant modifieLe;

  public CategorieMetier(String nom, String description) {
    this(null, nom, description, Instant.now(), Instant.now());
  }

  /** Reconstitue une categorie deja enregistree, identifiant et dates compris. */
  public CategorieMetier(
      Long id, String nom, String description, Instant creeLe, Instant modifieLe) {
    this.id = id;
    this.nom = exigerNom(nom);
    this.description = normaliserDescription(description);
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public void modifier(String nouveauNom, String nouvelleDescription) {
    this.nom = exigerNom(nouveauNom);
    this.description = normaliserDescription(nouvelleDescription);
    this.modifieLe = Instant.now();
  }

  private static String exigerNom(String nom) {
    if (nom == null || nom.isBlank()) {
      throw new RegleMetierException("Le nom de la categorie est obligatoire");
    }
    return nom.trim();
  }

  private static String normaliserDescription(String description) {
    if (description == null || description.isBlank()) {
      return null;
    }
    return description.trim();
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
