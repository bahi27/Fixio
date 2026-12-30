package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;

/**
 * Fiche preparee par l'administrateur pour un artisan qui n'a pas encore de compte. Seule
 * l'empreinte du jeton de son lien est gardee.
 */
public record InvitationArtisan(
    Long id,
    String empreinte,
    String numeroSiret,
    String telephone,
    String nomAffichage,
    String villeIntervention,
    Long specialiteId,
    Instant expireLe) {

  public static final Duration VALIDITE = Duration.ofDays(7);

  public InvitationArtisan {
    if (telephone == null || telephone.isBlank()) {
      throw new RegleMetierException("Le telephone de l'artisan est obligatoire");
    }
    telephone = telephone.trim();
    numeroSiret = NumeroSiret.valider(numeroSiret);
    nomAffichage = TexteProfilArtisan.exigerNomAffichage(nomAffichage);
    villeIntervention = TexteProfilArtisan.exigerVille(villeIntervention);
  }

  public boolean estExpiree(Instant maintenant) {
    return !maintenant.isBefore(expireLe);
  }
}
