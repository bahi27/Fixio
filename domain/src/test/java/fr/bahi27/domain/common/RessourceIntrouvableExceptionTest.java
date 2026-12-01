package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RessourceIntrouvableExceptionTest {

  @Test
  void conserveSonMessage() {
    assertEquals("Introuvable", new RessourceIntrouvableException("Introuvable").getMessage());
  }
}
