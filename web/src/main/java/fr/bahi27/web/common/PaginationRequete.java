package fr.bahi27.web.common;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;

/** Toute liste est paginee et la taille maximale est imposee par le serveur. */
public final class PaginationRequete {

  public static final int TAILLE_MAX = 50;

  private PaginationRequete() {}

  public static PageRequete versPageRequete(int page, int taille) {
    if (taille > TAILLE_MAX) {
      throw new RegleMetierException(
          "La taille de page ne peut pas depasser " + TAILLE_MAX + " elements");
    }
    return new PageRequete(page, taille);
  }
}
