package fr.bahi27.persistence.request;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "piece_jointe")
public class PieceJointeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "demande_id", nullable = false)
  private Long demandeId;

  @Column(name = "nom_fichier", nullable = false)
  private String nomFichier;

  @Column(name = "cle_stockage", nullable = false)
  private String cleStockage;

  @Column(name = "type_mime", nullable = false)
  private String typeMime;

  @Column(name = "taille_octets", nullable = false)
  private Long tailleOctets;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  protected PieceJointeEntity() {
    // requis par JPA
  }

  public PieceJointeEntity(
      Long id,
      Long demandeId,
      String nomFichier,
      String cleStockage,
      String typeMime,
      Long tailleOctets,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.demandeId = demandeId;
    this.nomFichier = nomFichier;
    this.cleStockage = cleStockage;
    this.typeMime = typeMime;
    this.tailleOctets = tailleOctets;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public Long getId() {
    return id;
  }

  public Long getDemandeId() {
    return demandeId;
  }

  public String getNomFichier() {
    return nomFichier;
  }

  public String getCleStockage() {
    return cleStockage;
  }

  public String getTypeMime() {
    return typeMime;
  }

  public Long getTailleOctets() {
    return tailleOctets;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
