package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import org.junit.jupiter.api.Test;

class RegleMotDePasseTest {

  @Test
  void accepteUnMotDePasseDeDouzeCaracteres() {
    assertDoesNotThrow(() -> RegleMotDePasse.valider("motdepasse01"));
  }

  @Test
  void refuseUnMotDePasseTropCourt() {
    assertThrows(RegleMetierException.class, () -> RegleMotDePasse.valider("motdepasse1"));
  }

  @Test
  void refuseUnMotDePasseVide() {
    assertThrows(RegleMetierException.class, () -> RegleMotDePasse.valider("   "));
  }

  @Test
  void refuseUnMotDePasseEntoureDEspaces() {
    assertThrows(RegleMetierException.class, () -> RegleMotDePasse.valider(" motdepasse01 "));
  }

  @Test
  void refuseUnMotDePasseAuDelaDeSoixanteDouzeOctets() {
    String tropLong = "a".repeat(73);

    assertThrows(RegleMetierException.class, () -> RegleMotDePasse.valider(tropLong));
  }
}
