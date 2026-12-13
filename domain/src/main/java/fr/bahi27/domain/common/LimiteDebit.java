package fr.bahi27.domain.common;

import java.time.Duration;

/** Nombre maximal de requetes acceptees sur une fenetre de temps glissante. */
public record LimiteDebit(String nom, int maximum, Duration fenetre) {

  public LimiteDebit {
    if (nom == null || nom.isBlank()) {
      throw new IllegalArgumentException("Une limite de debit doit avoir un nom");
    }
    if (maximum < 1 || fenetre == null || !fenetre.isPositive()) {
      throw new IllegalArgumentException("Une limite de debit doit etre positive");
    }
  }
}
