package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class LimiteDebitTest {

  @Test
  void garde_ses_valeurs() {
    LimiteDebit limite = new LimiteDebit("connexion", 5, Duration.ofMinutes(1));

    assertEquals(5, limite.maximum());
    assertEquals(Duration.ofMinutes(1), limite.fenetre());
  }

  @Test
  void refuse_une_limite_qui_n_a_pas_de_sens() {
    assertInvalide(null, 5, Duration.ofMinutes(1));
    assertInvalide(" ", 5, Duration.ofMinutes(1));
    assertInvalide("connexion", 0, Duration.ofMinutes(1));
    assertInvalide("connexion", 5, null);
    assertInvalide("connexion", 5, Duration.ZERO);
  }

  private static void assertInvalide(String nom, int maximum, Duration fenetre) {
    assertThrows(IllegalArgumentException.class, () -> new LimiteDebit(nom, maximum, fenetre));
  }
}
