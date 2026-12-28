package fr.bahi27.domain.user;

import java.time.Duration;

/** Ce qu'un lien envoye par courriel permet de faire, et combien de temps. */
public enum UsageJeton {
  CONFIRMATION_EMAIL(Duration.ofHours(48)),
  REINITIALISATION_MOT_DE_PASSE(Duration.ofHours(1)),
  CHANGEMENT_EMAIL(Duration.ofHours(24));

  private final Duration validite;

  UsageJeton(Duration validite) {
    this.validite = validite;
  }

  public Duration validite() {
    return validite;
  }
}
