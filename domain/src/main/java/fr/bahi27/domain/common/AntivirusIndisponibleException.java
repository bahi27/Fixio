package fr.bahi27.domain.common;

/**
 * L'analyse antivirus n'a pas pu se faire : le fichier n'est pas accepte, l'envoi peut etre repris.
 */
public class AntivirusIndisponibleException extends RuntimeException {

  public AntivirusIndisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
