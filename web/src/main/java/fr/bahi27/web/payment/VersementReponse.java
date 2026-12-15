package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.TransfertArtisan;
import java.time.Instant;

/** Versement vu par son artisan : montants et statut, sans reference du prestataire. */
public record VersementReponse(
    Long missionId,
    long montantBrutCentimes,
    long commissionCentimes,
    long montantNetCentimes,
    String statut,
    Instant creeLe,
    Instant clotureLe) {

  public static VersementReponse depuis(TransfertArtisan transfert) {
    return new VersementReponse(
        transfert.getMissionId(),
        transfert.getMontantBrutCentimes(),
        transfert.getCommissionCentimes(),
        transfert.getMontantNetCentimes(),
        transfert.getStatut().name(),
        transfert.getCreeLe(),
        transfert.getClotureLe());
  }
}
