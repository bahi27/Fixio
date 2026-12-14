package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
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
@Table(name = "transfert_artisan")
public class TransfertArtisanEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "paiement_id", nullable = false, unique = true)
  private Long paiementId;

  @Column(name = "mission_id", nullable = false, unique = true)
  private Long missionId;

  @Column(name = "profil_artisan_id", nullable = false)
  private Long profilArtisanId;

  @Column(name = "montant_brut_centimes", nullable = false)
  private long montantBrutCentimes;

  @Column(name = "commission_centimes", nullable = false)
  private long commissionCentimes;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private StatutTransfert statut;

  @Column(name = "transfert_externe")
  private String transfertExterne;

  @Column(nullable = false)
  private int tentatives;

  @Column(name = "derniere_erreur", length = 120)
  private String derniereErreur;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "tente_le")
  private Instant tenteLe;

  @Column(name = "cloture_le")
  private Instant clotureLe;

  @Version
  @Column(nullable = false)
  private Long version;

  protected TransfertArtisanEntity() {
    // requis par JPA
  }

  static TransfertArtisanEntity depuis(TransfertArtisan transfert) {
    TransfertArtisanEntity entite = new TransfertArtisanEntity();
    entite.id = transfert.getId();
    entite.paiementId = transfert.getPaiementId();
    entite.missionId = transfert.getMissionId();
    entite.profilArtisanId = transfert.getProfilArtisanId();
    entite.montantBrutCentimes = transfert.getMontantBrutCentimes();
    entite.commissionCentimes = transfert.getCommissionCentimes();
    entite.creeLe = transfert.getCreeLe();
    entite.copierDepuis(transfert);
    return entite;
  }

  /** Seul ce qui peut changer apres la creation ; la version reste celle chargee. */
  void copierDepuis(TransfertArtisan transfert) {
    this.statut = transfert.getStatut();
    this.transfertExterne = transfert.getTransfertExterne();
    this.tentatives = transfert.getTentatives();
    this.derniereErreur = transfert.getDerniereErreur();
    this.tenteLe = transfert.getTenteLe();
    this.clotureLe = transfert.getClotureLe();
  }

  TransfertArtisan versDomaine() {
    return new TransfertArtisan(
        new TransfertArtisan.Reference(id, paiementId, missionId, profilArtisanId),
        new TransfertArtisan.Montants(montantBrutCentimes, commissionCentimes),
        new TransfertArtisan.Suivi(statut, transfertExterne, tentatives, derniereErreur),
        new TransfertArtisan.Dates(creeLe, tenteLe, clotureLe));
  }
}
