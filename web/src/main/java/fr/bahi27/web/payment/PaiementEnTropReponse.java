package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.PaiementEnTrop;
import java.time.Instant;

/** Tableau de bord : argent recu en trop, a rendre ou deja rendu au client. */
public record PaiementEnTropReponse(
    Long id,
    Long paiementId,
    String paiementExterne,
    long montantCentimes,
    String devise,
    String motif,
    String statut,
    int tentatives,
    Instant creeLe,
    Instant rembourseLe) {

  public static PaiementEnTropReponse depuis(PaiementEnTrop e) {
    return new PaiementEnTropReponse(
        e.getId(),
        e.getPaiementId(),
        e.getPaiementExterne(),
        e.getMontantCentimes(),
        e.getDevise(),
        e.getMotif().name(),
        e.getStatut().name(),
        e.getTentatives(),
        e.getCreeLe(),
        e.getRembourseLe());
  }
}
