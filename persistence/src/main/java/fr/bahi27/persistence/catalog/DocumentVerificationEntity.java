package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.DocumentVerification;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "document_verification")
public class DocumentVerificationEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "profil_artisan_id", nullable = false, updatable = false)
  private Long profilArtisanId;

  @Column(name = "nom_fichier", nullable = false, updatable = false)
  private String nomFichier;

  @Column(name = "cle_stockage", nullable = false, updatable = false)
  private String cleStockage;

  @Column(name = "type_mime", nullable = false, updatable = false)
  private String typeMime;

  @Column(name = "taille_octets", nullable = false, updatable = false)
  private long tailleOctets;

  @Column(name = "envoye_le", nullable = false, updatable = false)
  private Instant envoyeLe;

  @Column(name = "assurance", nullable = false)
  private boolean assurance;

  @Column(name = "supprimer_apres")
  private Instant supprimerApres;

  protected DocumentVerificationEntity() {
    // requis par JPA
  }

  static DocumentVerificationEntity depuis(DocumentVerification document) {
    DocumentVerificationEntity entite = new DocumentVerificationEntity();
    entite.id = document.getId();
    entite.profilArtisanId = document.getProfilArtisanId();
    entite.nomFichier = document.getNomFichier();
    entite.cleStockage = document.getCleStockage();
    entite.typeMime = document.getTypeMime();
    entite.tailleOctets = document.getTailleOctets();
    entite.assurance = document.estAssurance();
    entite.envoyeLe = document.getEnvoyeLe();
    entite.supprimerApres = document.getSupprimerApres();
    return entite;
  }

  DocumentVerification versDomaine() {
    return new DocumentVerification(
        id,
        profilArtisanId,
        nomFichier,
        cleStockage,
        typeMime,
        tailleOctets,
        assurance,
        envoyeLe,
        supprimerApres);
  }
}
