package fr.bahi27.domain.payment;

/** Le prestataire de paiement n'a pas repondu ou a refuse l'appel : rien n'est change chez nous. */
public class PrestataireIndisponibleException extends RuntimeException {

  public PrestataireIndisponibleException(String message) {
    super(message);
  }
}
