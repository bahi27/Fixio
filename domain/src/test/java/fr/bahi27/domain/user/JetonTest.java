package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class JetonTest {

  private static final Instant EMISSION = Instant.parse("2026-01-01T10:00:00Z");

  @Test
  void unJetonNonRevoqueEtNonExpireEstValide() {
    Jeton jeton = jeton(EMISSION.plusSeconds(3600));

    assertTrue(jeton.estValide(EMISSION.plusSeconds(60)));
  }

  @Test
  void unJetonExpireNEstPlusValide() {
    Jeton jeton = jeton(EMISSION.plusSeconds(3600));

    assertFalse(jeton.estValide(EMISSION.plusSeconds(3600)));
  }

  @Test
  void unJetonRevoqueNEstPlusValide() {
    Jeton jeton = jeton(EMISSION.plusSeconds(3600));

    jeton.revoquer(EMISSION.plusSeconds(60));

    assertFalse(jeton.estValide(EMISSION.plusSeconds(120)));
  }

  private Jeton jeton(Instant expiration) {
    return new Jeton(7L, "empreinte", EMISSION, expiration);
  }
}
