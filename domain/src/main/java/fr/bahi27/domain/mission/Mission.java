package fr.bahi27.domain.mission;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Travail convenu apres l'acceptation d'une offre. Le client et l'artisan se deduisent de l'offre ;
 * le prix final est celui de l'offre acceptee et ne change pas.
 */
public class Mission {

  private final Long id;
  private final Long offreId;
  private final Long prixFinalCentimes;
  private AdresseIntervention adresse;
  private Instant datePlanifiee;
  private Instant dateDebut;
  private Instant dateFin;
  private StatutMission statut;
  private final Instant creeLe;
  private Instant modifieLe;
  private String motifAnnulation;
  private Instant paiementEnvoyeLe;
  private Instant paiementRecuLe;

  public static final int LONGUEUR_MIN_MOTIF = 5;
  public static final int LONGUEUR_MAX_MOTIF = 500;

  private static final String PAIEMENT_APRES_LA_FIN =
      "Le paiement se declare une fois la mission terminee";

  /** Nouvelle mission, creee PLANIFIEE et sans date tant que l'intervention n'est pas fixee. */
  public Mission(
      Long offreId, Long prixFinalCentimes, AdresseIntervention adresse, Instant maintenant) {
    this(
        null,
        offreId,
        prixFinalCentimes,
        adresse,
        null,
        null,
        null,
        StatutMission.PLANIFIEE,
        maintenant,
        maintenant);
  }

  /** Reconstitue une mission deja enregistree, sans motif d'annulation. */
  public Mission(
      Long id,
      Long offreId,
      Long prixFinalCentimes,
      AdresseIntervention adresse,
      Instant datePlanifiee,
      Instant dateDebut,
      Instant dateFin,
      StatutMission statut,
      Instant creeLe,
      Instant modifieLe) {
    this(
        id,
        offreId,
        prixFinalCentimes,
        adresse,
        datePlanifiee,
        dateDebut,
        dateFin,
        statut,
        creeLe,
        modifieLe,
        null);
  }

  /** Reconstitue une mission deja enregistree, avec le motif d'une annulation par l'ADMIN. */
  public Mission(
      Long id,
      Long offreId,
      Long prixFinalCentimes,
      AdresseIntervention adresse,
      Instant datePlanifiee,
      Instant dateDebut,
      Instant dateFin,
      StatutMission statut,
      Instant creeLe,
      Instant modifieLe,
      String motifAnnulation) {
    if (offreId == null) {
      throw new RegleMetierException("La mission doit etre rattachee a une offre");
    }
    if (prixFinalCentimes == null || prixFinalCentimes <= 0) {
      throw new RegleMetierException("Le prix final doit etre strictement positif");
    }
    if (adresse == null) {
      throw new RegleMetierException("L'adresse d'intervention est obligatoire");
    }
    if (statut == null) {
      throw new RegleMetierException("Le statut de la mission est obligatoire");
    }
    this.id = id;
    this.offreId = offreId;
    this.prixFinalCentimes = prixFinalCentimes;
    this.adresse = adresse;
    this.datePlanifiee = datePlanifiee;
    this.dateDebut = dateDebut;
    this.dateFin = dateFin;
    this.statut = statut;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
    this.motifAnnulation = motifAnnulation;
  }

  /** Fixe ou deplace la date d'intervention, tant que la mission n'a pas demarre. */
  public static final String RUE_SUPPRIMEE = "Adresse supprimee";

  /**
   * Suppression du compte d'un participant : la rue disparait, code postal et ville restent. Une
   * mission planifiee ou en cours bloque la suppression du compte.
   */
  public void anonymiserAdresse(Instant maintenant) {
    if (statut == StatutMission.PLANIFIEE || statut == StatutMission.EN_COURS) {
      throw new RegleMetierException("Une mission en cours ne peut pas etre anonymisee");
    }
    adresse =
        new AdresseIntervention(
            RUE_SUPPRIMEE, adresse.codePostal(), adresse.ville(), adresse.pays());
    modifieLe = maintenant;
  }

  public void planifier(Instant date, Instant maintenant) {
    exigerStatut(StatutMission.PLANIFIEE, "Seule une mission planifiee peut changer de date");
    if (date == null || !date.isAfter(maintenant)) {
      throw new RegleMetierException("La date d'intervention doit etre dans le futur");
    }
    datePlanifiee = date;
    modifieLe = maintenant;
  }

  /** Une date doit avoir ete fixee, mais l'artisan peut commencer avant elle. */
  public void demarrer(Instant maintenant) {
    exigerStatut(StatutMission.PLANIFIEE, "Seule une mission planifiee peut demarrer");
    if (datePlanifiee == null) {
      throw new RegleMetierException("Fixez d'abord la date d'intervention");
    }
    dateDebut = maintenant;
    changerStatut(StatutMission.EN_COURS, maintenant);
  }

  public void terminer(Instant maintenant) {
    exigerStatut(StatutMission.EN_COURS, "Seule une mission en cours peut etre terminee");
    dateFin = maintenant;
    changerStatut(StatutMission.TERMINEE, maintenant);
  }

  public void annuler(Instant maintenant) {
    if (!estActive()) {
      throw new RegleMetierException("Seule une mission planifiee ou en cours peut etre annulee");
    }
    changerStatut(StatutMission.ANNULEE, maintenant);
  }

  /**
   * Annulation par l'administrateur, planifiee ou en cours : le motif, obligatoire, est lu par le
   * client et l'artisan dans le detail de la mission.
   */
  public void annulerAvecMotif(String motif, Instant maintenant) {
    String nettoye = motif == null ? "" : motif.strip().replaceAll("\\s+", " ");
    if (nettoye.length() < LONGUEUR_MIN_MOTIF || nettoye.length() > LONGUEUR_MAX_MOTIF) {
      throw new RegleMetierException(
          "Le motif d'annulation fait de "
              + LONGUEUR_MIN_MOTIF
              + " a "
              + LONGUEUR_MAX_MOTIF
              + " caracteres");
    }
    annuler(maintenant);
    motifAnnulation = nettoye;
  }

  /**
   * Le client paie l'artisan directement : il declare l'avoir fait, ou l'annule. Simple suivi, sans
   * effet sur la mission ni sur l'avis.
   */
  public void declarerPaiementEnvoye(boolean envoye, Instant maintenant) {
    exigerStatut(StatutMission.TERMINEE, PAIEMENT_APRES_LA_FIN);
    paiementEnvoyeLe = envoye ? maintenant : null;
  }

  /** L'artisan declare avoir recu le paiement, ou l'annule. */
  public void declarerPaiementRecu(boolean recu, Instant maintenant) {
    exigerStatut(StatutMission.TERMINEE, PAIEMENT_APRES_LA_FIN);
    paiementRecuLe = recu ? maintenant : null;
  }

  /** PLANIFIEE ou EN_COURS : la mission peut encore evoluer. */
  public boolean estActive() {
    return statut == StatutMission.PLANIFIEE || statut == StatutMission.EN_COURS;
  }

  private void exigerStatut(StatutMission attendu, String message) {
    if (statut != attendu) {
      throw new RegleMetierException(message);
    }
  }

  private void changerStatut(StatutMission nouveauStatut, Instant maintenant) {
    statut = nouveauStatut;
    modifieLe = maintenant;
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

  public AdresseIntervention getAdresse() {
    return adresse;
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

  public StatutMission getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public Instant getPaiementEnvoyeLe() {
    return paiementEnvoyeLe;
  }

  public Instant getPaiementRecuLe() {
    return paiementRecuLe;
  }

  public String getMotifAnnulation() {
    return motifAnnulation;
  }
}
