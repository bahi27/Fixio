package fr.bahi27.persistence.planification;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Deux instances simulees partagent la meme base : une seule obtient le bail a la fois. */
@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class VerrouTachesTest {

  private static final Instant T0 = Instant.parse("2030-01-01T10:00:00Z");
  private static final Duration BAIL = Duration.ofMinutes(9);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private JdbcClient jdbc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private VerrouTaches verrouSpring;

  @BeforeEach
  void vider() {
    jdbcTemplate.update("DELETE FROM verrou_tache");
  }

  private VerrouTaches instance(String nom, Instant maintenant) {
    return new VerrouTaches(jdbc, Clock.fixed(maintenant, ZoneOffset.UTC), nom);
  }

  @Test
  void la_premiere_instance_prend_le_bail_la_seconde_attend_son_expiration() {
    assertThat(instance("a", T0).prendre("purge", BAIL)).isTrue();
    assertThat(instance("b", T0.plusSeconds(60)).prendre("purge", BAIL)).isFalse();
    assertThat(instance("a", T0.plusSeconds(120)).prendre("purge", BAIL)).isFalse();
    assertThat(instance("b", T0.plus(BAIL)).prendre("purge", BAIL)).isTrue();
    assertThat(jdbcTemplate.queryForObject("SELECT instance FROM verrou_tache", String.class))
        .isEqualTo("b");
  }

  @Test
  void chaque_tache_a_son_propre_bail() {
    assertThat(instance("a", T0).prendre("purge", BAIL)).isTrue();
    assertThat(instance("b", T0).prendre("expiration", BAIL)).isTrue();
  }

  @Test
  void sous_essais_simultanes_une_seule_instance_gagne() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(8);
    try {
      var essais =
          IntStream.range(0, 8)
              .mapToObj(
                  i -> (Callable<Boolean>) () -> instance("i" + i, T0).prendre("course", BAIL))
              .toList();
      long gagnants = 0;
      for (Future<Boolean> resultat : pool.invokeAll(essais)) {
        gagnants += resultat.get() ? 1 : 0;
      }
      assertThat(gagnants).isEqualTo(1);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void le_composant_spring_utilise_l_horloge_reelle() {
    assertThat(verrouSpring.prendre("reelle", Duration.ofSeconds(30))).isTrue();
    assertThat(verrouSpring.prendre("reelle", Duration.ofSeconds(30))).isFalse();
  }
}
