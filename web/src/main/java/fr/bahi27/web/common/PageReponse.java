package fr.bahi27.web.common;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.function.Function;

/** Page renvoyee au client : contenu, position et total, jamais plus que la page demandee. */
public record PageReponse<T>(List<T> elements, int page, int taille, long total) {

  public static <T> PageReponse<T> depuis(PageResultat<T> resultat, PageRequete page) {
    return new PageReponse<>(resultat.elements(), page.numero(), page.taille(), resultat.total());
  }

  public static <S, D> PageReponse<D> depuis(
      PageResultat<S> resultat, PageRequete page, Function<S, D> conversion) {
    return new PageReponse<>(
        resultat.elements().stream().map(conversion).toList(),
        page.numero(),
        page.taille(),
        resultat.total());
  }
}
