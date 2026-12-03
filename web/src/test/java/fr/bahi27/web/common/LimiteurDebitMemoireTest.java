package fr.bahi27.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.common.LimiteDebit;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LimiteurDebitMemoireTest {

  private static final LimiteDebit CONNEXION =
      new LimiteDebit("connexion", 5, Duration.ofMinutes(1));
  private static final LimiteDebit API = new LimiteDebit("api", 5, Duration.ofMinutes(1));

  private final HorlogeReglable horloge = new HorlogeReglable();
  private final LimiteurDebitMemoire limiteur = new LimiteurDebitMemoire(horloge);

  @Test
  void accepte_le_maximum_puis_indique_le_temps_a_attendre() {
    epuiser("a");
    horloge.avancer(Duration.ofSeconds(20));

    assertThat(limiteur.compter(CONNEXION, "a")).hasValue(Duration.ofSeconds(40));
  }

  @Test
  void la_fenetre_glisse_et_un_refus_n_allonge_pas_l_attente() {
    epuiser("a");
    horloge.avancer(Duration.ofSeconds(59));
    assertThat(limiteur.compter(CONNEXION, "a")).isPresent();

    horloge.avancer(Duration.ofSeconds(1));

    assertThat(limiteur.compter(CONNEXION, "a")).isEmpty();
  }

  @Test
  void les_visiteurs_et_les_limites_sont_independants() {
    epuiser("a");

    assertThat(limiteur.compter(CONNEXION, "b")).isEmpty();
    assertThat(limiteur.compter(API, "a")).isEmpty();
  }

  @Test
  void les_visiteurs_partis_sont_oublies() {
    epuiser("a");
    horloge.avancer(Duration.ofSeconds(90));

    limiteur.compter(CONNEXION, "b");

    assertThat(limiteur.nombreDeVisiteursSuivis()).isEqualTo(1);
  }

  @Test
  void des_requetes_simultanees_ne_depassent_pas_la_limite() {
    AtomicInteger acceptees = new AtomicInteger();

    IntStream.range(0, 500)
        .parallel()
        .filter(numero -> limiteur.compter(CONNEXION, "a").isEmpty())
        .forEach(numero -> acceptees.incrementAndGet());

    assertThat(acceptees).hasValue(5);
  }

  private void epuiser(String visiteur) {
    for (int essai = 0; essai < CONNEXION.maximum(); essai++) {
      assertThat(limiteur.compter(CONNEXION, visiteur)).isEmpty();
    }
  }

  private static final class HorlogeReglable extends Clock {

    private Instant maintenant = Instant.parse("2026-12-03T10:00:00Z");

    private void avancer(Duration duree) {
      maintenant = maintenant.plus(duree);
    }

    @Override
    public Instant instant() {
      return maintenant;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }
  }
}
