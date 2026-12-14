package fr.bahi27.application.rgpd;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Lit toutes les pages d'une liste paginee (50 par page, la taille maximale). */
final class Pages {

  static final int TAILLE = 50;

  private Pages() {}

  static <T> List<T> toutes(Function<PageRequete, PageResultat<T>> lecture) {
    List<T> tous = new ArrayList<>();
    for (int numero = 0; ; numero++) {
      PageResultat<T> page = lecture.apply(new PageRequete(numero, TAILLE));
      tous.addAll(page.elements());
      if (page.elements().size() < TAILLE || tous.size() >= page.total()) {
        return tous;
      }
    }
  }
}
