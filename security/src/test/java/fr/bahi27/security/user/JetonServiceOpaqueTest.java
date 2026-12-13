package fr.bahi27.security.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JetonServiceOpaqueTest {

  private final JetonServiceOpaque service = new JetonServiceOpaque();

  @Test
  void leJetonGenereFaitQuaranteTroisCaracteresSansRemplissage() {
    String jeton = service.generer();

    assertThat(jeton).hasSize(43).doesNotContain("=", "+", "/");
  }

  @Test
  void milleJetonsGeneresSontTousDifferents() {
    Set<String> jetons = new HashSet<>();
    for (int i = 0; i < 1000; i++) {
      jetons.add(service.generer());
    }

    assertThat(jetons).hasSize(1000);
  }

  @Test
  void lEmpreinteEstStablePourUnMemeJeton() {
    String jeton = service.generer();

    assertThat(service.empreinte(jeton)).isEqualTo(service.empreinte(jeton)).hasSize(43);
  }

  @Test
  void leJetonCsrfEstStablePropreASaSessionEtDistinctDuJetonEtDeSonEmpreinte() {
    String jeton = service.generer();

    assertThat(service.jetonCsrf(jeton))
        .isEqualTo(service.jetonCsrf(jeton))
        .hasSize(43)
        .isNotEqualTo(jeton)
        .isNotEqualTo(service.empreinte(jeton))
        .isNotEqualTo(service.jetonCsrf(service.generer()));
  }

  @Test
  void lEmpreinteNeContientPasLeJetonEnClair() {
    String jeton = service.generer();

    assertThat(service.empreinte(jeton)).isNotEqualTo(jeton);
  }
}
