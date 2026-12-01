package fr.bahi27.domain.common;

/** Le role est le bon, mais une condition manque (par exemple un profil artisan non verifie). */
public class AccesInterditException extends RuntimeException {

  public AccesInterditException(String message) {
    super(message);
  }
}
