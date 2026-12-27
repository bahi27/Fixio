package fr.bahi27.persistence.mission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "mission")
public class MissionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "offre_id", nullable = false)
  private Long offreId;

  @Column(name = "prix_final_centimes", nullable = false)
  private Long prixFinalCentimes;

  @Column(nullable = false)
  private String rue;

  @Column(name = "code_postal", nullable = false)
  private String codePostal;

  @Column(nullable = false)
  private String ville;

  @Column(nullable = false)
  private String pays;

  @Column(name = "date_planifiee")
  private Instant datePlanifiee;

  @Column(name = "date_debut")
  private Instant dateDebut;

  @Column(name = "date_fin")
  private Instant dateFin;

  @Column(nullable = false)
  private String statut;

  /** Verrouillage optimiste : demarrer, terminer et annuler ne peuvent pas se croiser. */
  @Version
  @Column(nullable = false)
  private Long version;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  @Column(name = "motif_annulation")
  private String motifAnnulation;

  @Column(name = "paiement_envoye_le")
  private Instant paiementEnvoyeLe;

  @Column(name = "paiement_recu_le")
  private Instant paiementRecuLe;

  protected MissionEntity() {
    // requis par JPA
  }

  public MissionEntity(
      Long id,
      Long offreId,
      Long prixFinalCentimes,
      String rue,
      String codePostal,
      String ville,
      String pays,
      Instant datePlanifiee,
      Instant dateDebut,
      Instant dateFin,
      String statut,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.offreId = offreId;
    this.prixFinalCentimes = prixFinalCentimes;
    this.rue = rue;
    this.codePostal = codePostal;
    this.ville = ville;
    this.pays = pays;
    this.datePlanifiee = datePlanifiee;
    this.dateDebut = dateDebut;
    this.dateFin = dateFin;
    this.statut = statut;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  /** Copie l'etat modifiable : l'offre, le prix et l'adresse sont figes a la creation. */
  void copierDepuis(MissionEntity source) {
    // Seule la rue peut changer dans l'adresse : effacee a la suppression d'un compte (RGPD).
    this.rue = source.rue;
    this.datePlanifiee = source.datePlanifiee;
    this.dateDebut = source.dateDebut;
    this.dateFin = source.dateFin;
    this.statut = source.statut;
    this.modifieLe = source.modifieLe;
    this.motifAnnulation = source.motifAnnulation;
    this.paiementEnvoyeLe = source.paiementEnvoyeLe;
    this.paiementRecuLe = source.paiementRecuLe;
  }

  /** Paiement direct : ce que le client et l'artisan ont declare, ou null. */
  void definirPaiementDirect(Instant envoyeLe, Instant recuLe) {
    this.paiementEnvoyeLe = envoyeLe;
    this.paiementRecuLe = recuLe;
  }

  public Instant getPaiementEnvoyeLe() {
    return paiementEnvoyeLe;
  }

  public Instant getPaiementRecuLe() {
    return paiementRecuLe;
  }

  /** Motif d'une annulation par l'administrateur, ou null. */
  void definirMotifAnnulation(String motifAnnulation) {
    this.motifAnnulation = motifAnnulation;
  }

  public String getMotifAnnulation() {
    return motifAnnulation;
  }

  public Long getId() {
    return id;
  }

  public Long getOffreId() {
    return offreId;
  }

  public Long getPrixFinalCentimes() {
    return prixFinalCentimes;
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

  public Instant getDatePlanifiee() {
    return datePlanifiee;
  }

  public Instant getDateDebut() {
    return dateDebut;
  }

  public Instant getDateFin() {
    return dateFin;
  }

  public String getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
