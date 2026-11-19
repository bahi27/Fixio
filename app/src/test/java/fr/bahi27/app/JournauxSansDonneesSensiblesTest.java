package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Les journaux ne doivent contenir ni mot de passe ni email complet. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class JournauxSansDonneesSensiblesTest {

  private static final String EMAIL = "secret.journal@exemple.fr";
  private static final String MOT_DE_PASSE = "motdepasse-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void ne_journalise_ni_mot_de_passe_ni_email_complet() throws Exception {
    poster(
        """
        {"email":"%s","motDePasse":"%s","nom":"Dupont","prenom":"Jean",
         "telephone":null,"role":"CLIENT"}
        """
            .formatted(EMAIL, MOT_DE_PASSE),
        "/api/auth/inscription");

    String journaux = capturerJournauxPendantLaConnexion();

    assertThat(journaux).isNotEmpty();
    assertThat(journaux).doesNotContain(MOT_DE_PASSE);
    assertThat(journaux).doesNotContain("mauvais-mot-de-passe");
    assertThat(journaux).doesNotContain(EMAIL);
  }

  private String capturerJournauxPendantLaConnexion() throws Exception {
    Logger racine = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    ListAppender<ILoggingEvent> capture = new ListAppender<>();
    capture.start();
    racine.addAppender(capture);
    try {
      poster(
          """
          {"email":"%s","motDePasse":"mauvais-mot-de-passe"}
          """
              .formatted(EMAIL),
          "/api/auth/connexion");
      poster(
          """
          {"email":"%s","motDePasse":"%s"}
          """
              .formatted(EMAIL, MOT_DE_PASSE),
          "/api/auth/connexion");
    } finally {
      racine.detachAppender(capture);
    }
    return capture.list.stream()
        .map(ILoggingEvent::getFormattedMessage)
        .collect(Collectors.joining("\n"));
  }

  private void poster(String corps, String chemin) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corps))
            .build();
    HttpResponse<Void> response =
        HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.discarding());
    assertThat(response.statusCode()).isLessThan(500);
  }
}
