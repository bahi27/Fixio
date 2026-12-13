package fr.bahi27.domain.common;

import java.time.Duration;

/**
 * L'utilisateur a atteint le nombre maximal d'elements ouverts. Il doit en fermer un, ou attendre :
 * le delai est une indication pour les outils automatiques, pas une promesse.
 */
public class QuotaAtteintException extends RuntimeException {

  public static final Duration DELAI_AVANT_NOUVEL_ESSAI = Duration.ofHours(1);

  public QuotaAtteintException(String message) {
    super(message);
  }
}
