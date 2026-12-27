package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.DetecteurCoordonnees;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Metier d'une categorie. Le client et l'artisan ne choisissent que le metier general de chaque
 * categorie (meme nom qu'elle) ; les metiers precis d'avant restent pour les donnees existantes.
 */
public class Specialite {

  /** Nom du metier general de la categorie Autre (V27) : une precision le remplace a l'ecran. */
  public static final String AUTRE = "Autre";

  public static final int LONGUEUR_MAX_PRECISION = 100;

  private final Long id;
  private final Long categorieId;
  private String nom;
  private String description;
  private final boolean generale;
  private final Instant creeLe;
  private Instant modifieLe;

  public Specialite(Long categorieId, String nom, String description) {
    this(null, categorieId, nom, description, false, Instant.now(), Instant.now());
  }

  /** Le metier general d'une nouvelle categorie, a son nom. */
  public static Specialite generaleDe(CategorieMetier categorie) {
    Instant maintenant = Instant.now();
    return new Specialite(
        null,
        categorie.getId(),
        categorie.getNom(),
        categorie.getDescription(),
        true,
        maintenant,
        maintenant);
  }

  /** Reconstitue un metier precis deja enregistre, identifiant et dates compris. */
  public Specialite(
      Long id,
      Long categorieId,
      String nom,
      String description,
      Instant creeLe,
      Instant modifieLe) {
    this(id, categorieId, nom, description, false, creeLe, modifieLe);
  }

  /** Reconstitue une specialite deja enregistree, generale ou non. */
  public Specialite(
      Long id,
      Long categorieId,
      String nom,
      String description,
      boolean generale,
      Instant creeLe,
      Instant modifieLe) {
    if (categorieId == null) {
      throw new RegleMetierException("La specialite doit appartenir a une categorie");
    }
    this.id = id;
    this.categorieId = categorieId;
    this.nom = exigerNom(nom);
    this.description = normaliserDescription(description);
    this.generale = generale;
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
      throw new RegleMetierException("Le nom de la specialite est obligatoire");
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

  public Long getCategorieId() {
    return categorieId;
  }

  public String getNom() {
    return nom;
  }

  public String getDescription() {
    return description;
  }

  public boolean estGenerale() {
    return generale;
  }

  public boolean estAutre() {
    return generale && AUTRE.equals(nom);
  }

  /**
   * La precision qui accompagne ce metier : obligatoire pour Autre, ignoree pour un autre metier.
   * Elle s'affiche a tous, donc ni telephone ni email (les coordonnees passent par la mission).
   */
  public String verifierPrecision(String precision) {
    if (!estAutre()) {
      return null;
    }
    if (precision == null || precision.isBlank()) {
      throw new RegleMetierException("Precisez votre besoin");
    }
    String nettoyee = precision.trim();
    if (nettoyee.length() > LONGUEUR_MAX_PRECISION) {
      throw new RegleMetierException("La precision ne peut pas depasser 100 caracteres");
    }
    if (DetecteurCoordonnees.contientCoordonnees(nettoyee)) {
      throw new RegleMetierException("La precision ne doit contenir ni telephone ni email");
    }
    return nettoyee;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
