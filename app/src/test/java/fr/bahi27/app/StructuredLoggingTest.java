package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.LoggingEvent;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

class StructuredLoggingTest {

  private final String patternConsole = patternDeLaConfiguration();

  /** En UTC (machines GitHub), le decalage s'ecrit Z ; ailleurs +hh:mm. Les deux sont ISO 8601. */
  @Test
  void formatDeLogContientHorodatageIsoNiveauLoggerEtMessage() {
    String ligne = formater("fr.bahi27.app.StructuredLoggingTest");

    assertThat(ligne)
        .matches(
            "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}(Z|[+-]\\d{2}:\\d{2}) \\[main\\] INFO"
                + "\\s+fr\\.bahi27\\.app\\.StructuredLoggingTest - Message de controle\\s*$");
  }

  @Test
  void formatDeLogNeContientNiMotDePasseNiUtilisateur() {
    String ligne = formater("fr.bahi27.app.StructuredLoggingTest");

    assertThat(ligne).doesNotContain("password").doesNotContain("username");
  }

  private String formater(String nomLogger) {
    PatternLayout layout = new PatternLayout();
    layout.setContext(new LoggerContext());
    layout.setPattern(patternConsole);
    layout.start();
    return layout.doLayout(evenementInfo(nomLogger));
  }

  private LoggingEvent evenementInfo(String nomLogger) {
    LoggingEvent evenement = new LoggingEvent();
    evenement.setLoggerName(nomLogger);
    evenement.setLevel(Level.INFO);
    evenement.setThreadName("main");
    evenement.setMessage("Message de controle");
    return evenement;
  }

  private String patternDeLaConfiguration() {
    try {
      List<PropertySource<?>> sources =
          new YamlPropertySourceLoader()
              .load("application", new ClassPathResource("application.yml"));
      return (String) sources.get(0).getProperty("logging.pattern.console");
    } catch (IOException e) {
      throw new IllegalStateException("application.yml illisible", e);
    }
  }
}
