package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Passage de la pagination maison du domaine vers celle de Spring Data. */
final class PaginationJpa {

  private PaginationJpa() {}

  static Pageable versPageable(PageRequete page, Sort tri) {
    return PageRequest.of(page.numero(), page.taille(), tri);
  }

  static <T, D> PageResultat<D> versPageResultat(Page<T> page, Function<T, D> conversion) {
    return new PageResultat<>(
        page.getContent().stream().map(conversion).toList(), page.getTotalElements());
  }
}
