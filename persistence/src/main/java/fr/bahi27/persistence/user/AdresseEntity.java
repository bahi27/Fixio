package fr.bahi27.persistence.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "adresse")
public class AdresseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "utilisateur_id", nullable = false)
  private Long utilisateurId;

  @Column(nullable = false)
  private String rue;

  @Column(name = "code_postal", nullable = false)
  private String codePostal;

  @Column(nullable = false)
  private String ville;

  @Column(nullable = false)
  private String pays;

  @Column(name = "par_defaut", nullable = false)
  private boolean parDefaut;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  /** Null tant que le proprietaire n'a pas supprime l'adresse. */
  @Column(name = "supprimee_le")
  private Instant supprimeeLe;

  protected AdresseEntity() {
    // requis par JPA
  }

  public AdresseEntity(
      Long id,
      Long utilisateurId,
      String rue,
      String codePostal,
      String ville,
      String pays,
      boolean parDefaut,
      Instant creeLe,
      Instant modifieLe,
      Instant supprimeeLe) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.rue = rue;
    this.codePostal = codePostal;
    this.ville = ville;
    this.pays = pays;
    this.parDefaut = parDefaut;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
    this.supprimeeLe = supprimeeLe;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getRue() {
    return rue;
  }

  public String getCodePostal() {
    return codePostal;
  }

  public String getVille() {
    return ville;
  }

  public String getPays() {
    return pays;
  }

  public boolean isParDefaut() {
    return parDefaut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public Instant getSupprimeeLe() {
    return supprimeeLe;
  }
}
