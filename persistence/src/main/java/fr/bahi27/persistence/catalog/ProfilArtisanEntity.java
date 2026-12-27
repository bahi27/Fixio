package fr.bahi27.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "profil_artisan")
public class ProfilArtisanEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "utilisateur_id", nullable = false)
  private Long utilisateurId;

  @Column(name = "nom_affichage", nullable = false)
  private String nomAffichage;

  @Column(name = "numero_siret")
  private String numeroSiret;

  @Column(name = "ville_intervention", nullable = false)
  private String villeIntervention;

  @Column(name = "ville_normalisee", nullable = false)
  private String villeNormalisee;

  private String description;

  @Column(nullable = false)
  private boolean disponible;

  @Column(name = "statut_verification", nullable = false)
  private String statutVerification;

  @Column(name = "note_moyenne", nullable = false)
  private double noteMoyenne;

  @Column(name = "nombre_avis", nullable = false)
  private int nombreAvis;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  @Column(name = "resultat_annuaire", nullable = false)
  private String resultatAnnuaire = "NON_CONTROLE";

  @Column(name = "motif_refus")
  private String motifRefus;

  @Column(name = "decide_le")
  private Instant decideLe;

  @Column(name = "moyens_paiement", nullable = false)
  private String moyensPaiement = "";

  protected ProfilArtisanEntity() {
    // requis par JPA
  }

  public ProfilArtisanEntity(
      Long id,
      Long utilisateurId,
      String nomAffichage,
      String numeroSiret,
      String villeIntervention,
      String villeNormalisee,
      String description,
      boolean disponible,
      String statutVerification,
      double noteMoyenne,
      int nombreAvis,
      Instant creeLe,
      Instant modifieLe) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.nomAffichage = nomAffichage;
    this.numeroSiret = numeroSiret;
    this.villeIntervention = villeIntervention;
    this.villeNormalisee = villeNormalisee;
    this.description = description;
    this.disponible = disponible;
    this.statutVerification = statutVerification;
    this.noteMoyenne = noteMoyenne;
    this.nombreAvis = nombreAvis;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getNomAffichage() {
    return nomAffichage;
  }

  public String getNumeroSiret() {
    return numeroSiret;
  }

  public String getVilleIntervention() {
    return villeIntervention;
  }

  public String getVilleNormalisee() {
    return villeNormalisee;
  }

  public String getDescription() {
    return description;
  }

  public boolean isDisponible() {
    return disponible;
  }

  public String getStatutVerification() {
    return statutVerification;
  }

  public double getNoteMoyenne() {
    return noteMoyenne;
  }

  public int getNombreAvis() {
    return nombreAvis;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  void definirSuivi(String resultatAnnuaire, String motifRefus, Instant decideLe) {
    this.resultatAnnuaire = resultatAnnuaire;
    this.motifRefus = motifRefus;
    this.decideLe = decideLe;
  }

  void definirMoyensPaiement(String moyensPaiement) {
    this.moyensPaiement = moyensPaiement;
  }

  public String getMoyensPaiement() {
    return moyensPaiement;
  }

  public String getResultatAnnuaire() {
    return resultatAnnuaire;
  }

  public String getMotifRefus() {
    return motifRefus;
  }

  public Instant getDecideLe() {
    return decideLe;
  }
}
