package fr.bahi27.app.planification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExecutionUniqueTest {

  private final List<String> demandes = new ArrayList<>();
  private int executions;

  @Test
  void la_tache_s_execute_seulement_avec_le_bail() {
    ExecutionUnique accordee = new ExecutionUnique(this::noter);
    ExecutionUnique refusee = new ExecutionUnique((nom, bail) -> false);

    assertThat(accordee.executer("purge", Duration.ofMinutes(5), () -> executions++)).isTrue();
    assertThat(refusee.executer("purge", Duration.ofMinutes(5), () -> executions++)).isFalse();

    assertThat(executions).isEqualTo(1);
    assertThat(demandes).containsExactly("purge PT5M");
  }

  private boolean noter(String nom, Duration bail) {
    demandes.add(nom + " " + bail);
    return true;
  }
}
