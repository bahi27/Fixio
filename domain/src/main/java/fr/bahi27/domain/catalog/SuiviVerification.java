package fr.bahi27.domain.catalog;

import java.time.Instant;

/**
 * Trace de la verification d'un profil : controle de l'annuaire, motif d'un refus et date de la
 * decision de l'administrateur.
 */
public record SuiviVerification(ResultatAnnuaire annuaire, String motifRefus, Instant decideLe) {

  public SuiviVerification {
    if (annuaire == null) {
      annuaire = ResultatAnnuaire.NON_CONTROLE;
    }
  }

  public static SuiviVerification initial() {
    return new SuiviVerification(ResultatAnnuaire.NON_CONTROLE, null, null);
  }
}
