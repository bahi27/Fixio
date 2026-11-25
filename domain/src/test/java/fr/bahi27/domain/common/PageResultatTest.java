package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResultatTest {

  @Test
  void conserveLesElementsEtLeTotal() {
    PageResultat<String> page = new PageResultat<>(List.of("a", "b"), 2L);

    assertEquals(List.of("a", "b"), page.elements());
    assertEquals(2L, page.total());
  }

  @Test
  void neDependPasDeLaListeFournie() {
    List<String> source = new ArrayList<>(List.of("a"));
    PageResultat<String> page = new PageResultat<>(source, 1L);

    source.add("b");

    assertEquals(1, page.elements().size());
  }

  @Test
  void refuseUneListeNulle() {
    assertThrows(RegleMetierException.class, () -> new PageResultat<String>(null, 0L));
  }

  @Test
  void refuseUnTotalNegatif() {
    assertThrows(RegleMetierException.class, () -> new PageResultat<String>(List.of(), -1L));
  }

  @Test
  void accepteUnePageVide() {
    PageResultat<String> page = new PageResultat<>(List.of(), 0L);

    assertTrue(page.elements().isEmpty());
  }
}
