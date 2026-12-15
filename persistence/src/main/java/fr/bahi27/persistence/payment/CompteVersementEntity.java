package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.EtatCompteVersement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "compte_versement")
public class CompteVersementEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "profil_artisan_id", nullable = false, unique = true)
  private Long profilArtisanId;

  @Column(name = "compte_externe", nullable = false, unique = true)
  private String compteExterne;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private EtatCompteVersement etat;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "etat_le", nullable = false)
  private Instant etatLe;

  @Version
  @Column(nullable = false)
  private Long version;

  protected CompteVersementEntity() {
    // requis par JPA
  }

  static CompteVersementEntity depuis(CompteVersement compte) {
    CompteVersementEntity entite = new CompteVersementEntity();
    entite.id = compte.getId();
    entite.profilArtisanId = compte.getProfilArtisanId();
    entite.compteExterne = compte.getCompteExterne();
    entite.creeLe = compte.getCreeLe();
    entite.copierDepuis(compte);
    return entite;
  }

  /** Seul l'etat change ; la version reste celle chargee. */
  void copierDepuis(CompteVersement compte) {
    this.etat = compte.getEtat();
    this.etatLe = compte.getEtatLe();
  }

  CompteVersement versDomaine() {
    return new CompteVersement(id, profilArtisanId, compteExterne, etat, creeLe, etatLe);
  }
}
