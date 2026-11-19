package fr.bahi27.domain.common;

import java.util.List;

/** Page d'elements retournee par un repository, avec le nombre total d'elements. */
public record PageResultat<T>(List<T> elements, long total) {

  public PageResultat {
    if (elements == null) {
      throw new RegleMetierException("Les elements de la page sont obligatoires");
    }
    if (total < 0) {
      throw new RegleMetierException("Le total ne peut pas etre negatif");
    }
    elements = List.copyOf(elements);
  }
}
