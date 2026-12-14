package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutPaiement;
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
@Table(name = "paiement_mission")
public class PaiementMissionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "mission_id", nullable = false, unique = true)
  private Long missionId;

  @Column(name = "client_id", nullable = false)
  private Long clientId;

  @Column(name = "profil_artisan_id", nullable = false)
  private Long profilArtisanId;

  @Column(name = "montant_centimes", nullable = false)
  private long montantCentimes;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private StatutPaiement statut;

  @Column(name = "session_externe")
  private String sessionExterne;

  @Column(name = "paiement_externe")
  private String paiementExterne;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "paye_le")
  private Instant payeLe;

  @Column(name = "litige_le")
  private Instant litigeLe;

  @Column(name = "cloture_le")
  private Instant clotureLe;

  @Version
  @Column(nullable = false)
  private Long version;

  protected PaiementMissionEntity() {
    // requis par JPA
  }

  static PaiementMissionEntity depuis(PaiementMission paiement) {
    PaiementMissionEntity entite = new PaiementMissionEntity();
    entite.id = paiement.getId();
    entite.missionId = paiement.getMissionId();
    entite.clientId = paiement.getClientId();
    entite.profilArtisanId = paiement.getProfilArtisanId();
    entite.montantCentimes = paiement.getMontantCentimes();
    entite.creeLe = paiement.getCreeLe();
    entite.copierDepuis(paiement);
    return entite;
  }

  /** Seul ce qui peut changer apres la creation ; la version reste celle chargee. */
  void copierDepuis(PaiementMission paiement) {
    this.statut = paiement.getStatut();
    this.sessionExterne = paiement.getSessionExterne();
    this.paiementExterne = paiement.getPaiementExterne();
    this.payeLe = paiement.getPayeLe();
    this.litigeLe = paiement.getLitigeLe();
    this.clotureLe = paiement.getClotureLe();
  }

  PaiementMission versDomaine() {
    return new PaiementMission(
        new PaiementMission.Reference(id, missionId, clientId, profilArtisanId, montantCentimes),
        statut,
        new PaiementMission.Externe(sessionExterne, paiementExterne),
        new PaiementMission.Dates(creeLe, payeLe, litigeLe, clotureLe));
  }
}
