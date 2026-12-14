package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.PaiementMission;
import java.time.Instant;

/** Tableau de bord : les references du prestataire servent a retrouver le paiement chez lui. */
public record PaiementAdminReponse(
    Long id,
    Long missionId,
    Long clientId,
    Long profilArtisanId,
    long montantCentimes,
    String statut,
    String sessionExterne,
    String paiementExterne,
    Instant creeLe,
    Instant payeLe,
    Instant litigeLe,
    Instant clotureLe) {

  public static PaiementAdminReponse depuis(PaiementMission p) {
    return new PaiementAdminReponse(
        p.getId(),
        p.getMissionId(),
        p.getClientId(),
        p.getProfilArtisanId(),
        p.getMontantCentimes(),
        p.getStatut().name(),
        p.getSessionExterne(),
        p.getPaiementExterne(),
        p.getCreeLe(),
        p.getPayeLe(),
        p.getLitigeLe(),
        p.getClotureLe());
  }
}
