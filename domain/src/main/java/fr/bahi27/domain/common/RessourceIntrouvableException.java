package fr.bahi27.domain.common;

/**
 * Ressource absente, ou appartenant a un autre utilisateur : les deux cas sont volontairement
 * confondus pour ne pas reveler l'existence d'une donnee d'autrui.
 */
public class RessourceIntrouvableException extends RuntimeException {

  public RessourceIntrouvableException(String message) {
    super(message);
  }
}
