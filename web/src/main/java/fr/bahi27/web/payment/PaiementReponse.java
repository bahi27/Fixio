package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.PaiementMission;
import java.time.Instant;

/**
 * Paiement vu par un participant de la mission (client ou artisan) : ni identifiant de compte ni
 * reference chez le prestataire.
 */
public record PaiementReponse(
    Long missionId,
    String statut,
    long montantCentimes,
    boolean litige,
    Instant creeLe,
    Instant payeLe,
    Instant clotureLe) {

  public static PaiementReponse depuis(PaiementMission paiement) {
    return new PaiementReponse(
        paiement.getMissionId(),
        paiement.getStatut().name(),
        paiement.getMontantCentimes(),
        paiement.estEnLitige(),
        paiement.getCreeLe(),
        paiement.getPayeLe(),
        paiement.getClotureLe());
  }
}
