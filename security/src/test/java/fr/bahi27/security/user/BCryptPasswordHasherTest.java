package fr.bahi27.security.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BCryptPasswordHasherTest {

  private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();

  @Test
  void leMotDePasseHacheNeContientPasLeMotDePasseEnClair() {
    String hash = hasher.hacher("motdepasse-solide");

    assertThat(hash).startsWith("$2a$12$").doesNotContain("motdepasse-solide");
  }

  @Test
  void deuxHachagesDuMemeMotDePasseSontDifferents() {
    String premier = hasher.hacher("motdepasse-solide");
    String second = hasher.hacher("motdepasse-solide");

    assertThat(premier).isNotEqualTo(second);
  }

  @Test
  void leBonMotDePasseCorrespondAuHachage() {
    String hash = hasher.hacher("motdepasse-solide");

    assertThat(hasher.correspond("motdepasse-solide", hash)).isTrue();
  }

  @Test
  void unMauvaisMotDePasseNeCorrespondPas() {
    String hash = hasher.hacher("motdepasse-solide");

    assertThat(hasher.correspond("motdepasse-faux", hash)).isFalse();
  }
}
