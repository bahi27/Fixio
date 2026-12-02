package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccesInterditExceptionTest {

  @Test
  void conserveSonMessage() {
    assertEquals("Interdit", new AccesInterditException("Interdit").getMessage());
  }
}
