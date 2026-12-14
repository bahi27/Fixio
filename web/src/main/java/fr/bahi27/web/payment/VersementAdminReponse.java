package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.TransfertArtisan;
import java.time.Instant;

/** Tableau de bord : la reference du prestataire sert a retrouver le transfert chez lui. */
public record VersementAdminReponse(
    Long id,
    Long paiementId,
    Long missionId,
    Long profilArtisanId,
    long montantBrutCentimes,
    long commissionCentimes,
    long montantNetCentimes,
    String statut,
    String transfertExterne,
    int tentatives,
    String derniereErreur,
    Instant creeLe,
    Instant tenteLe,
    Instant clotureLe) {

  public static VersementAdminReponse depuis(TransfertArtisan t) {
    return new VersementAdminReponse(
        t.getId(),
        t.getPaiementId(),
        t.getMissionId(),
        t.getProfilArtisanId(),
        t.getMontantBrutCentimes(),
        t.getCommissionCentimes(),
        t.getMontantNetCentimes(),
        t.getStatut().name(),
        t.getTransfertExterne(),
        t.getTentatives(),
        t.getDerniereErreur(),
        t.getCreeLe(),
        t.getTenteLe(),
        t.getClotureLe());
  }
}
