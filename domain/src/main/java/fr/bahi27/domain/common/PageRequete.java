package fr.bahi27.domain.common;

/** Demande de pagination : numero de page a partir de zero et nombre d'elements par page. */
public record PageRequete(int numero, int taille) {

  public PageRequete {
    if (numero < 0) {
      throw new RegleMetierException("Le numero de page ne peut pas etre negatif");
    }
    if (taille <= 0) {
      throw new RegleMetierException("La taille de page doit etre superieure a zero");
    }
  }
}
