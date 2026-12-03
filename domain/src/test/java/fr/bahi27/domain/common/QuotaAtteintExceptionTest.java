package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class QuotaAtteintExceptionTest {

  @Test
  void conserve_son_message() {
    assertEquals("Trop de demandes", new QuotaAtteintException("Trop de demandes").getMessage());
  }
}
