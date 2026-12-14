package fr.bahi27.domain.common;

import java.time.Instant;

/** Criteres de consultation du journal ; un critere nul n'est pas applique. */
public record FiltreAudit(
    ActionAudit action,
    Long acteurId,
    CibleAudit cible,
    Long cibleId,
    Instant depuis,
    Instant jusqua) {

  public FiltreAudit {
    if (depuis != null && jusqua != null && jusqua.isBefore(depuis)) {
      throw new RegleMetierException("La fin de la periode precede son debut");
    }
  }

  public static FiltreAudit aucun() {
    return new FiltreAudit(null, null, null, null, null, null);
  }
}
