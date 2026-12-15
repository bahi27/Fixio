package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Paiement d'une mission par son client, garde en sequestre chez le prestataire jusqu'a la fin
 * confirmee. Un seul par mission. Aucune donnee de carte : seulement les references du prestataire.
 */
public class PaiementMission {

  public static final String DEJA_PAYE = "La mission est deja payee";
  public static final String NON_PAYE = "Le paiement de la mission n'est pas recu";
  public static final String EN_LITIGE = "Le paiement est conteste : l'administration tranche";

  private final Long id;
  private final Long missionId;
  private final Long clientId;
  private final Long profilArtisanId;
  private final long montantCentimes;
  private StatutPaiement statut;
  private String sessionExterne;
  private String paiementExterne;
  private Instant litigeLe;
  private final Instant creeLe;
  private Instant payeLe;
  private Instant clotureLe;

  public static PaiementMission demander(
      Long missionId,
      Long clientId,
      Long profilArtisanId,
      long montantCentimes,
      Instant maintenant) {
    return new PaiementMission(
        new Reference(null, missionId, clientId, profilArtisanId, montantCentimes),
        StatutPaiement.EN_ATTENTE,
        new Externe(null, null),
        new Dates(maintenant, null, null, null));
  }

  /** Identite du paiement : ce qui ne change jamais. */
  public record Reference(
      Long id, Long missionId, Long clientId, Long profilArtisanId, long montantCentimes) {}

  /** Identifiants chez le prestataire : session de paiement et paiement. */
  public record Externe(String session, String paiement) {}

  /** Creation, paiement recu, litige ouvert, liberation ou remboursement. */
  public record Dates(Instant creeLe, Instant payeLe, Instant litigeLe, Instant clotureLe) {}

  /** Reconstitue un paiement deja enregistre. */
  public PaiementMission(Reference reference, StatutPaiement statut, Externe externe, Dates dates) {
    if (reference.missionId() == null
        || reference.clientId() == null
        || reference.profilArtisanId() == null) {
      throw new RegleMetierException("Un paiement exige une mission, un client et un artisan");
    }
    if (reference.montantCentimes() <= 0) {
      throw new RegleMetierException("Le montant d'un paiement est positif");
    }
    this.id = reference.id();
    this.missionId = reference.missionId();
    this.clientId = reference.clientId();
    this.profilArtisanId = reference.profilArtisanId();
    this.montantCentimes = reference.montantCentimes();
    this.statut = statut;
    this.sessionExterne = externe.session();
    this.paiementExterne = externe.paiement();
    this.creeLe = dates.creeLe();
    this.payeLe = dates.payeLe();
    this.litigeLe = dates.litigeLe();
    this.clotureLe = dates.clotureLe();
  }

  /** Nouvelle session de paiement : la precedente a pu expirer ou etre abandonnee. */
  public void ouvrirSession(String session) {
    exiger(StatutPaiement.EN_ATTENTE, DEJA_PAYE);
    this.sessionExterne = session;
  }

  /** Paiement recu : rejouer la confirmation ne change rien. */
  public void confirmerPaye(String paiement, Instant maintenant) {
    if (statut != StatutPaiement.EN_ATTENTE) {
      return;
    }
    this.statut = StatutPaiement.PAYE;
    this.paiementExterne = paiement;
    this.payeLe = maintenant;
  }

  /** Fin confirmee par le client : l'argent est du a l'artisan. Pas pendant un litige. */
  public void libererParLeClient(Instant maintenant) {
    if (estEnLitige()) {
      throw new RegleMetierException(EN_LITIGE);
    }
    liberer(maintenant);
  }

  /** Decision de l'administration, litige compris. */
  public void liberer(Instant maintenant) {
    exiger(StatutPaiement.PAYE, NON_PAYE);
    this.statut = StatutPaiement.LIBERE;
    this.clotureLe = maintenant;
  }

  /**
   * Paye ou libere : apres la liberation, le service verifie d'abord qu'aucun transfert n'est parti
   * vers l'artisan.
   */
  public void rembourser(Instant maintenant) {
    if (!estRemboursable()) {
      throw new RegleMetierException(NON_PAYE);
    }
    this.statut = StatutPaiement.REMBOURSE;
    this.clotureLe = maintenant;
  }

  /** Remboursement constate chez le prestataire (fait depuis son tableau de bord, par exemple). */
  public void constaterRembourse(Instant maintenant) {
    if (estRemboursable()) {
      rembourser(maintenant);
    }
  }

  public boolean estRemboursable() {
    return statut == StatutPaiement.PAYE || statut == StatutPaiement.LIBERE;
  }

  public boolean estLibere() {
    return statut == StatutPaiement.LIBERE;
  }

  /** Contestation ouverte par la banque du client : la premiere date est gardee. */
  public void signalerLitige(Instant maintenant) {
    if (litigeLe == null) {
      this.litigeLe = maintenant;
    }
  }

  public boolean estPaye() {
    return statut == StatutPaiement.PAYE;
  }

  public boolean estEnLitige() {
    return litigeLe != null;
  }

  /**
   * Litige ouvert apres la liberation : l'argent ne part plus tout seul. Un litige plus ancien a
   * deja ete tranche par l'administration, qui a libere les fonds.
   */
  public boolean estContesteDepuisLaLiberation() {
    return estLibere() && litigeLe != null && litigeLe.isAfter(clotureLe);
  }

  private void exiger(StatutPaiement attendu, String message) {
    if (statut != attendu) {
      throw new RegleMetierException(message);
    }
  }

  public Long getId() {
    return id;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getClientId() {
    return clientId;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public long getMontantCentimes() {
    return montantCentimes;
  }

  public StatutPaiement getStatut() {
    return statut;
  }

  public String getSessionExterne() {
    return sessionExterne;
  }

  public String getPaiementExterne() {
    return paiementExterne;
  }

  public Instant getLitigeLe() {
    return litigeLe;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getPayeLe() {
    return payeLe;
  }

  public Instant getClotureLe() {
    return clotureLe;
  }
}
