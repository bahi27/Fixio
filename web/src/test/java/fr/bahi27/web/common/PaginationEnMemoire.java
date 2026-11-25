package fr.bahi27.web.common;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;

/** Decoupage d'une liste en page, comme le ferait la base. */
public final class PaginationEnMemoire {

  private PaginationEnMemoire() {}

  public static <T> PageResultat<T> extraire(List<T> elements, PageRequete page) {
    int debut = page.numero() * page.taille();
    if (debut >= elements.size()) {
      return new PageResultat<>(List.of(), elements.size());
    }
    int fin = Math.min(debut + page.taille(), elements.size());
    return new PageResultat<>(elements.subList(debut, fin), elements.size());
  }
}
