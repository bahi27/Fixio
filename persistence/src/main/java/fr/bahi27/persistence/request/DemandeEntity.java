package fr.bahi27.persistence.request;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "demande")
public class DemandeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "client_id", nullable = false)
  private Long clientId;

  @Column(name = "specialite_id", nullable = false)
  private Long specialiteId;

  @Column(name = "adresse_id", nullable = false)
  private Long adresseId;

  @Column(name = "code_postal", nullable = false)
  private String codePostal;

  @Column(nullable = false)
  private String ville;

  @Column(nullable = false)
  private String titre;

  @Column(nullable = false)
  private String description;

  @Column(name = "budget_min_centimes", nullable = false)
  private Long budgetMinCentimes;

  @Column(name = "budget_max_centimes", nullable = false)
  private Long budgetMaxCentimes;

  @Column(nullable = false)
  private String urgence;

  @Column(name = "date_intervention_souhaitee", nullable = false)
  private Instant dateInterventionSouhaitee;

  @Column(nullable = false)
  private String statut;

  /** Verrouillage optimiste : la mise a jour echoue si une autre requete est passee avant. */
  @Version
  @Column(nullable = false)
  private Long version;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  @Column(name = "masquee_le")
  private Instant masqueeLe;

  @Column(name = "precision_metier", length = 100)
  private String precisionMetier;

  protected DemandeEntity() {
    // requis par JPA
  }

  public DemandeEntity(
      Long id,
      Long clientId,
      Long specialiteId,
      Long adresseId,
      String codePostal,
      String ville,
      String titre,
      String description,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      String urgence,
      Instant dateInterventionSouhaitee,
      String statut,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.clientId = clientId;
    this.creeLe = creeLe;
    this.specialiteId = specialiteId;
    this.adresseId = adresseId;
    this.codePostal = codePostal;
    this.ville = ville;
    this.titre = titre;
    this.description = description;
    this.budgetMinCentimes = budgetMinCentimes;
    this.budgetMaxCentimes = budgetMaxCentimes;
    this.urgence = urgence;
    this.dateInterventionSouhaitee = dateInterventionSouhaitee;
    this.statut = statut;
    this.modifieLe = modifieLe;
  }

  /** Copie l'etat modifiable sans toucher a l'identifiant ni a la version lue. */
  void copierDepuis(DemandeEntity source) {
    this.specialiteId = source.specialiteId;
    this.adresseId = source.adresseId;
    this.codePostal = source.codePostal;
    this.ville = source.ville;
    this.titre = source.titre;
    this.description = source.description;
    this.budgetMinCentimes = source.budgetMinCentimes;
    this.budgetMaxCentimes = source.budgetMaxCentimes;
    this.urgence = source.urgence;
    this.dateInterventionSouhaitee = source.dateInterventionSouhaitee;
    this.statut = source.statut;
    this.modifieLe = source.modifieLe;
    this.masqueeLe = source.masqueeLe;
    this.precisionMetier = source.precisionMetier;
  }

  /** Date du masquage par la moderation, ou null pour une demande visible. */
  void definirMasquage(Instant masqueeLe) {
    this.masqueeLe = masqueeLe;
  }

  void definirPrecisionMetier(String precisionMetier) {
    this.precisionMetier = precisionMetier;
  }

  public String getPrecisionMetier() {
    return precisionMetier;
  }

  public Instant getMasqueeLe() {
    return masqueeLe;
  }

  public Long getId() {
    return id;
  }

  public Long getClientId() {
    return clientId;
  }

  public Long getSpecialiteId() {
    return specialiteId;
  }

  public Long getAdresseId() {
    return adresseId;
  }

  public String getCodePostal() {
    return codePostal;
  }

  public String getVille() {
    return ville;
  }

  public String getTitre() {
    return titre;
  }

  public String getDescription() {
    return description;
  }

  public Long getBudgetMinCentimes() {
    return budgetMinCentimes;
  }

  public Long getBudgetMaxCentimes() {
    return budgetMaxCentimes;
  }

  public String getUrgence() {
    return urgence;
  }

  public Instant getDateInterventionSouhaitee() {
    return dateInterventionSouhaitee;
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
