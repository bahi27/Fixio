package fr.bahi27.web.payment;

import fr.bahi27.domain.payment.CompteVersement;
import java.time.Instant;

/** Tableau de bord : l'identifiant du compte sert a le retrouver chez le prestataire. */
public record CompteVersementAdminReponse(
    Long id,
    Long profilArtisanId,
    String compteExterne,
    String etat,
    Instant creeLe,
    Instant etatLe) {

  public static CompteVersementAdminReponse depuis(CompteVersement c) {
    return new CompteVersementAdminReponse(
        c.getId(),
        c.getProfilArtisanId(),
        c.getCompteExterne(),
        c.getEtat().name(),
        c.getCreeLe(),
        c.getEtatLe());
  }
}
