package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Versement d'une mission a son artisan : le montant paye par le client, moins la commission. Un
 * seul par mission. Il est reserve (EN_COURS) avant chaque appel au prestataire, pour qu'un
 * remboursement ne puisse pas croiser un transfert.
 */
public class TransfertArtisan {

  public static final String DEJA_VERSE = "Le versement a l'artisan est deja fait";
  public static final String EN_COURS = "Un versement est en cours : reessayez dans un instant";
  public static final String NON_VERSE = "Le versement n'est pas fait";
  public static final String CLOS = "Ce versement est clos";
  public static final int LONGUEUR_MAX_ERREUR = 120;

  private final Long id;
  private final Long paiementId;
  private final Long missionId;
  private final Long profilArtisanId;
  private final long montantBrutCentimes;
  private final long commissionCentimes;
  private StatutTransfert statut;
  private String transfertExterne;
  private int tentatives;
  private String derniereErreur;
  private final Instant creeLe;
  private Instant tenteLe;
  private Instant clotureLe;

  /** Montants : brut paye par le client, commission gardee par la plateforme. */
  public record Montants(long brutCentimes, long commissionCentimes) {}

  /** Suivi des appels au prestataire. */
  public record Suivi(
      StatutTransfert statut, String transfertExterne, int tentatives, String derniereErreur) {}

  /** Creation, derniere tentative, versement fait ou annule. */
  public record Dates(Instant creeLe, Instant tenteLe, Instant clotureLe) {}

  /** Identite du transfert : ce qui ne change jamais. */
  public record Reference(Long id, Long paiementId, Long missionId, Long profilArtisanId) {}

  /** Fonds liberes : le transfert attend le compte actif de l'artisan. */
  public static TransfertArtisan preparer(
      PaiementMission paiement, Commission commission, Instant maintenant) {
    long brut = paiement.getMontantCentimes();
    return new TransfertArtisan(
        new Reference(
            null, paiement.getId(), paiement.getMissionId(), paiement.getProfilArtisanId()),
        new Montants(brut, commission.sur(brut)),
        new Suivi(StatutTransfert.EN_ATTENTE_COMPTE, null, 0, null),
        new Dates(maintenant, null, null));
  }

  /** Reconstitue un transfert deja enregistre. */
  public TransfertArtisan(Reference reference, Montants montants, Suivi suivi, Dates dates) {
    if (reference.paiementId() == null
        || reference.missionId() == null
        || reference.profilArtisanId() == null) {
      throw new RegleMetierException("Un versement exige un paiement, une mission et un artisan");
    }
    if (montants.commissionCentimes() < 0
        || montants.commissionCentimes() >= montants.brutCentimes()) {
      throw new RegleMetierException("La commission est positive et inferieure au montant");
    }
    this.id = reference.id();
    this.paiementId = reference.paiementId();
    this.missionId = reference.missionId();
    this.profilArtisanId = reference.profilArtisanId();
    this.montantBrutCentimes = montants.brutCentimes();
    this.commissionCentimes = montants.commissionCentimes();
    this.statut = suivi.statut();
    this.transfertExterne = suivi.transfertExterne();
    this.tentatives = suivi.tentatives();
    this.derniereErreur = suivi.derniereErreur();
    this.creeLe = dates.creeLe();
    this.tenteLe = dates.tenteLe();
    this.clotureLe = dates.clotureLe();
  }

  /** Reserve l'appel au prestataire : une tentative de plus. */
  public void reserver(Instant maintenant) {
    if (statut == StatutTransfert.EFFECTUE) {
      throw new RegleMetierException(DEJA_VERSE);
    }
    if (statut == StatutTransfert.ANNULE) {
      throw new RegleMetierException(CLOS);
    }
    this.statut = StatutTransfert.EN_COURS;
    this.tentatives++;
    this.tenteLe = maintenant;
  }

  /** Transfert cree chez le prestataire ; un evenement rejoue ne change rien. */
  public void reussir(String externe, Instant maintenant) {
    if (statut == StatutTransfert.EFFECTUE || statut == StatutTransfert.ANNULE) {
      return;
    }
    this.statut = StatutTransfert.EFFECTUE;
    this.transfertExterne = externe;
    this.derniereErreur = null;
    this.clotureLe = maintenant;
  }

  /** L'appel a echoue : nouvelle tentative plus tard. Le motif est un nom court, sans donnee. */
  public void echouer(String erreur, Instant maintenant) {
    if (statut != StatutTransfert.EN_COURS) {
      return;
    }
    this.statut = StatutTransfert.A_RELANCER;
    this.derniereErreur = tronquer(erreur);
    this.tenteLe = maintenant;
  }

  /** Le compte n'etait pas actif au moment de l'appel : on attend son activation. */
  public void attendreCompte() {
    if (statut == StatutTransfert.EN_COURS) {
      this.statut = StatutTransfert.EN_ATTENTE_COMPTE;
    }
  }

  /** Relance demandee par l'administration : le compteur de tentatives repart de zero. */
  public void autoriserRelance() {
    if (statut != StatutTransfert.A_RELANCER && statut != StatutTransfert.EN_ATTENTE_COMPTE) {
      throw new RegleMetierException(CLOS);
    }
    this.tentatives = 0;
  }

  /** Remboursement du client avant tout transfert : il n'y aura pas de versement. */
  public void abandonner(Instant maintenant) {
    if (statut == StatutTransfert.EN_COURS) {
      throw new RegleMetierException(EN_COURS);
    }
    if (statut == StatutTransfert.EFFECTUE) {
      throw new RegleMetierException(DEJA_VERSE);
    }
    fermer(maintenant);
  }

  /** Transfert annule chez le prestataire ; un evenement rejoue ne change rien. */
  public void constaterAnnule(Instant maintenant) {
    if (statut == StatutTransfert.EFFECTUE) {
      fermer(maintenant);
    }
  }

  private void fermer(Instant maintenant) {
    if (statut != StatutTransfert.ANNULE) {
      this.statut = StatutTransfert.ANNULE;
      this.clotureLe = maintenant;
    }
  }

  public void exigerEffectue() {
    if (statut != StatutTransfert.EFFECTUE) {
      throw new RegleMetierException(NON_VERSE);
    }
  }

  /** Vrai tant que l'argent peut encore partir vers l'artisan. */
  public boolean estOuvert() {
    return statut != StatutTransfert.EFFECTUE && statut != StatutTransfert.ANNULE;
  }

  public long getMontantNetCentimes() {
    return montantBrutCentimes - commissionCentimes;
  }

  private static String tronquer(String erreur) {
    if (erreur == null) {
      return null;
    }
    return erreur.length() > LONGUEUR_MAX_ERREUR
        ? erreur.substring(0, LONGUEUR_MAX_ERREUR)
        : erreur;
  }

  public Long getId() {
    return id;
  }

  public Long getPaiementId() {
    return paiementId;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public long getMontantBrutCentimes() {
    return montantBrutCentimes;
  }

  public long getCommissionCentimes() {
    return commissionCentimes;
  }

  public StatutTransfert getStatut() {
    return statut;
  }

  public String getTransfertExterne() {
    return transfertExterne;
  }

  public int getTentatives() {
    return tentatives;
  }

  public String getDerniereErreur() {
    return derniereErreur;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getTenteLe() {
    return tenteLe;
  }

  public Instant getClotureLe() {
    return clotureLe;
  }
}
