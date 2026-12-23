package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Argent recu sans pouvoir payer la mission : un second paiement reussi, ou un montant different du
 * prix. Il est rendu au client ; un echec du remboursement se relance depuis l'administration.
 */
public class PaiementEnTrop {

  static final String DEJA_REMBOURSE = "Ce paiement en trop est deja rembourse";

  private final Long id;
  private final Long paiementId;
  private final String paiementExterne;
  private final long montantCentimes;
  private final String devise;
  private final Motif motif;
  private Statut statut;
  private int tentatives;
  private final Instant creeLe;
  private Instant rembourseLe;

  /** SECOND_PAIEMENT : la mission etait deja payee. MONTANT_INATTENDU : pas le prix attendu. */
  public enum Motif {
    SECOND_PAIEMENT,
    MONTANT_INATTENDU
  }

  public enum Statut {
    A_REMBOURSER,
    REMBOURSE
  }

  /** Remboursement : nombre d'essais, date de reussite. */
  public record Suivi(Statut statut, int tentatives, Instant creeLe, Instant rembourseLe) {}

  public static PaiementEnTrop relever(
      Long paiementId, PaiementRecu recu, Motif motif, Instant maintenant) {
    return new PaiementEnTrop(
        null, paiementId, recu, motif, new Suivi(Statut.A_REMBOURSER, 0, maintenant, null));
  }

  /** Reconstitue un paiement en trop deja enregistre. */
  public PaiementEnTrop(Long id, Long paiementId, PaiementRecu recu, Motif motif, Suivi suivi) {
    if (paiementId == null || recu.paiementExterne() == null || motif == null) {
      throw new RegleMetierException(
          "Un paiement en trop exige un paiement, sa reference, un motif");
    }
    this.id = id;
    this.paiementId = paiementId;
    this.paiementExterne = recu.paiementExterne();
    this.montantCentimes = recu.montantCentimes();
    this.devise = recu.devise();
    this.motif = motif;
    this.statut = suivi.statut();
    this.tentatives = suivi.tentatives();
    this.creeLe = suivi.creeLe();
    this.rembourseLe = suivi.rembourseLe();
  }

  /**
   * Cle d'idempotence d'un nouvel essai : un refus garde par le prestataire sous l'ancienne cle ne
   * bloque pas la relance, et rembourser deux fois est impossible (le prestataire refuse de rendre
   * plus que le paiement).
   */
  public String nouvelleTentative() {
    if (statut == Statut.REMBOURSE) {
      throw new RegleMetierException(DEJA_REMBOURSE);
    }
    tentatives++;
    return "remboursement-en-trop-" + id + "-" + tentatives;
  }

  public void constaterRembourse(Instant maintenant) {
    if (statut == Statut.A_REMBOURSER) {
      statut = Statut.REMBOURSE;
      rembourseLe = maintenant;
    }
  }

  public Long getId() {
    return id;
  }

  public Long getPaiementId() {
    return paiementId;
  }

  public String getPaiementExterne() {
    return paiementExterne;
  }

  public long getMontantCentimes() {
    return montantCentimes;
  }

  public String getDevise() {
    return devise;
  }

  public Motif getMotif() {
    return motif;
  }

  public Statut getStatut() {
    return statut;
  }

  public int getTentatives() {
    return tentatives;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getRembourseLe() {
    return rembourseLe;
  }
}
