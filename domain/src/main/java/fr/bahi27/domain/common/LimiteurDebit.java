package fr.bahi27.domain.common;

import java.time.Duration;
import java.util.Optional;

/** Port vers le compteur de requetes qui protege l'application des abus. */
public interface LimiteurDebit {

  /**
   * Compte une requete du visiteur. Vide si elle est acceptee ; sinon le temps a attendre avant le
   * prochain essai utile. Une requete refusee n'allonge pas l'attente.
   */
  Optional<Duration> compter(LimiteDebit limite, String visiteur);
}
