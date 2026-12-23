package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementRecu;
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
@Table(name = "paiement_en_trop")
public class PaiementEnTropEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "paiement_id", nullable = false)
  private Long paiementId;

  @Column(name = "paiement_externe", nullable = false, unique = true)
  private String paiementExterne;

  @Column(name = "montant_centimes", nullable = false)
  private long montantCentimes;

  @Column(nullable = false, length = 3)
  private String devise;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private PaiementEnTrop.Motif motif;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private PaiementEnTrop.Statut statut;

  @Column(nullable = false)
  private int tentatives;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "rembourse_le")
  private Instant rembourseLe;

  @Version
  @Column(nullable = false)
  private Long version;

  protected PaiementEnTropEntity() {
    // requis par JPA
  }

  static PaiementEnTropEntity depuis(PaiementEnTrop enTrop) {
    PaiementEnTropEntity entite = new PaiementEnTropEntity();
    entite.id = enTrop.getId();
    entite.paiementId = enTrop.getPaiementId();
    entite.paiementExterne = enTrop.getPaiementExterne();
    entite.montantCentimes = enTrop.getMontantCentimes();
    entite.devise = enTrop.getDevise();
    entite.motif = enTrop.getMotif();
    entite.creeLe = enTrop.getCreeLe();
    entite.copierDepuis(enTrop);
    return entite;
  }

  /** Seul le suivi du remboursement change ; la version reste celle chargee. */
  void copierDepuis(PaiementEnTrop enTrop) {
    this.statut = enTrop.getStatut();
    this.tentatives = enTrop.getTentatives();
    this.rembourseLe = enTrop.getRembourseLe();
  }

  PaiementEnTrop versDomaine() {
    return new PaiementEnTrop(
        id,
        paiementId,
        new PaiementRecu(paiementId, null, paiementExterne, montantCentimes, devise),
        motif,
        new PaiementEnTrop.Suivi(statut, tentatives, creeLe, rembourseLe));
  }
}
