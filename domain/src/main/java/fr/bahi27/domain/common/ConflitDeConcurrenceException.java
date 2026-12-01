package fr.bahi27.domain.common;

/**
 * Levee quand une donnee a ete modifiee par une autre requete entre sa lecture et son
 * enregistrement. La requete perdante doit etre relancee par l'utilisateur.
 */
public class ConflitDeConcurrenceException extends RuntimeException {

  public ConflitDeConcurrenceException(String message) {
    super(message);
  }
}
