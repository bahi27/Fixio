package fr.bahi27.web.common;

/** Levee quand le role de l'utilisateur connecte n'a pas acces a l'endpoint. */
public class AccesRefuseException extends RuntimeException {

  public AccesRefuseException() {
    super("Acces refuse");
  }
}
