package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PageRequeteTest {

  @Test
  void conserveLeNumeroEtLaTaille() {
    PageRequete page = new PageRequete(2, 20);

    assertEquals(2, page.numero());
    assertEquals(20, page.taille());
  }

  @Test
  void refuseUnNumeroDePageNegatif() {
    assertThrows(RegleMetierException.class, () -> new PageRequete(-1, 20));
  }

  @Test
  void refuseUneTailleNulleOuNegative() {
    assertThrows(RegleMetierException.class, () -> new PageRequete(0, 0));
    assertThrows(RegleMetierException.class, () -> new PageRequete(0, -5));
  }
}
