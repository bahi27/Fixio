package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConflitDeConcurrenceExceptionTest {

  @Test
  void conserveSonMessage() {
    assertEquals("Conflit", new ConflitDeConcurrenceException("Conflit").getMessage());
  }
}
