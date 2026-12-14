package fr.bahi27.domain.request;

import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;

/** Proposition d'un artisan sur une demande. Seule une offre EN_ATTENTE peut encore changer. */
public class Offre {

  /** Cent mille euros : au-dela, la saisie est forcement une erreur pour un travail d'artisan. */
  public static final long PRIX_MAX_CENTIMES = 10_000_000L;

  public static final int LONGUEUR_MAX_DESCRIPTION = 2000;
  public static final int NOMBRE_MAX_EN_ATTENTE = 50;
  public static final Duration VALIDITE_MAX = Duration.ofDays(30);

  private final Long id;
  private final Long demandeId;
  private final Long artisanId;
  private Long prixProposeCentimes;
  private String description;
  private Double dureeEstimeeHeures;
  private Instant dateExpiration;
  private StatutOffre statut;
  private final Instant creeLe;
  private Instant modifieLe;

  /** Nouvelle offre, toujours EN_ATTENTE. artisanId est l'identifiant du profil artisan. */
  public Offre(
      Long demandeId,
      Long artisanId,
      Long prixProposeCentimes,
      String description,
      Double dureeEstimeeHeures,
      Instant dateExpiration,
      Instant maintenant) {
    this(
        null,
        demandeId,
        artisanId,
        prixProposeCentimes,
        description,
        dureeEstimeeHeures,
        dateExpiration,
        StatutOffre.EN_ATTENTE,
        maintenant,
        maintenant);
    verifierExpiration(dateExpiration, maintenant);
  }

  /** Reconstitue une offre deja enregistree. */
  public Offre(
      Long id,
      Long demandeId,
      Long artisanId,
      Long prixProposeCentimes,
      String description,
      Double dureeEstimeeHeures,
      Instant dateExpiration,
      StatutOffre statut,
      Instant creeLe,
      Instant modifieLe) {
    if (demandeId == null || artisanId == null) {
      throw new RegleMetierException("L'offre doit etre rattachee a une demande et a un artisan");
    }
    if (statut == null) {
      throw new RegleMetierException("Le statut de l'offre est obligatoire");
    }
    this.id = id;
    this.demandeId = demandeId;
    this.artisanId = artisanId;
    this.statut = statut;
    this.creeLe = creeLe;
    appliquerContenu(prixProposeCentimes, description, dureeEstimeeHeures, dateExpiration);
    this.modifieLe = modifieLe;
  }

  public static void verifierQuota(long nombreEnAttente) {
    if (nombreEnAttente >= NOMBRE_MAX_EN_ATTENTE) {
      throw new QuotaAtteintException(
          "Vous avez déjà "
              + NOMBRE_MAX_EN_ATTENTE
              + " offres en attente : retirez-en une avant d'en proposer une autre");
    }
  }

  public void modifier(
      Long prixProposeCentimes,
      String description,
      Double dureeEstimeeHeures,
      Instant dateExpiration,
      Instant maintenant) {
    exigerEnAttente("Seule une offre en attente peut etre modifiee");
    verifierExpiration(dateExpiration, maintenant);
    appliquerContenu(prixProposeCentimes, description, dureeEstimeeHeures, dateExpiration);
    modifieLe = maintenant;
  }

  /** Une offre expiree mais pas encore traitee par la tache planifiee ne peut pas etre acceptee. */
  public void accepter(Instant maintenant) {
    exigerEnAttente("Seule une offre en attente peut etre acceptee");
    if (estExpiree(maintenant)) {
      throw new RegleMetierException("Cette offre a expire");
    }
    changerStatut(StatutOffre.ACCEPTEE, maintenant);
  }

  public void refuser(Instant maintenant) {
    exigerEnAttente("Seule une offre en attente peut etre refusee");
    changerStatut(StatutOffre.REFUSEE, maintenant);
  }

  public void retirer(Instant maintenant) {
    exigerEnAttente("Seule une offre en attente peut etre retiree");
    changerStatut(StatutOffre.RETIREE, maintenant);
  }

  public void expirer(Instant maintenant) {
    exigerEnAttente("Seule une offre en attente peut expirer");
    if (!estExpiree(maintenant)) {
      throw new RegleMetierException("Cette offre n'a pas encore expire");
    }
    changerStatut(StatutOffre.EXPIREE, maintenant);
  }

  public boolean estExpiree(Instant maintenant) {
    return !dateExpiration.isAfter(maintenant);
  }

  public boolean estEnAttente() {
    return statut == StatutOffre.EN_ATTENTE;
  }

  private void appliquerContenu(
      Long prixProposeCentimes,
      String description,
      Double dureeEstimeeHeures,
      Instant dateExpiration) {
    verifierPrix(prixProposeCentimes);
    verifierDuree(dureeEstimeeHeures);
    if (dateExpiration == null) {
      throw new RegleMetierException("La date d'expiration est obligatoire");
    }
    this.prixProposeCentimes = prixProposeCentimes;
    this.description = normaliserDescription(description);
    this.dureeEstimeeHeures = dureeEstimeeHeures;
    this.dateExpiration = dateExpiration;
  }

  private static void verifierPrix(Long prixCentimes) {
    if (prixCentimes == null || prixCentimes <= 0) {
      throw new RegleMetierException("Le prix propose doit etre strictement positif");
    }
    if (prixCentimes > PRIX_MAX_CENTIMES) {
      throw new RegleMetierException(
          "Le prix propose ne peut pas depasser " + PRIX_MAX_CENTIMES + " centimes");
    }
  }

  private static void verifierDuree(Double dureeHeures) {
    if (dureeHeures == null
        || dureeHeures.isNaN()
        || dureeHeures.isInfinite()
        || dureeHeures <= 0) {
      throw new RegleMetierException("La duree estimee doit etre strictement positive");
    }
  }

  private static void verifierExpiration(Instant dateExpiration, Instant maintenant) {
    if (dateExpiration == null) {
      return;
    }
    if (!dateExpiration.isAfter(maintenant)) {
      throw new RegleMetierException("La date d'expiration doit etre dans le futur");
    }
    if (dateExpiration.isAfter(maintenant.plus(VALIDITE_MAX))) {
      throw new RegleMetierException("Une offre ne peut pas etre valable plus de 30 jours");
    }
  }

  /** Suppression du compte de l'artisan : le texte libre disparait, prix et statut restent. */
  public void anonymiser(Instant maintenant) {
    description = null;
    modifieLe = maintenant;
  }

  private static String normaliserDescription(String description) {
    if (description == null || description.isBlank()) {
      return null;
    }
    String descriptionNettoyee = description.trim();
    if (descriptionNettoyee.length() > LONGUEUR_MAX_DESCRIPTION) {
      throw new RegleMetierException(
          "La description ne peut pas depasser " + LONGUEUR_MAX_DESCRIPTION + " caracteres");
    }
    return descriptionNettoyee;
  }

  private void exigerEnAttente(String message) {
    if (statut != StatutOffre.EN_ATTENTE) {
      throw new RegleMetierException(message);
    }
  }

  private void changerStatut(StatutOffre nouveauStatut, Instant maintenant) {
    statut = nouveauStatut;
    modifieLe = maintenant;
  }

  public Long getId() {
    return id;
  }

  public Long getDemandeId() {
    return demandeId;
  }

  public Long getArtisanId() {
    return artisanId;
  }

  public Long getPrixProposeCentimes() {
    return prixProposeCentimes;
  }

  public String getDescription() {
    return description;
  }

  public Double getDureeEstimeeHeures() {
    return dureeEstimeeHeures;
  }

  public Instant getDateExpiration() {
    return dateExpiration;
  }

  public StatutOffre getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
