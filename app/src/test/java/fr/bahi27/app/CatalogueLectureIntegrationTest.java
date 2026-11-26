package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Le catalogue se lit sans jeton : categories et specialites ne contiennent aucune donnee privee.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CatalogueLectureIntegrationTest {

  private static final Pattern ID_CATEGORIE_PLOMBERIE =
      Pattern.compile("\\{\"id\":(\\d+),\"nom\":\"Plomberie\"");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void les_categories_sont_consultables_sans_jeton() throws Exception {
    HttpResponse<String> response = obtenir("/api/categories");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body())
        .contains("Plomberie")
        .contains("Serrurerie")
        .contains("\"total\":6");
  }

  @Test
  void les_categories_sont_paginees() throws Exception {
    HttpResponse<String> premierePage = obtenir("/api/categories?page=0&taille=2");
    HttpResponse<String> secondePage = obtenir("/api/categories?page=1&taille=2");

    assertThat(premierePage.body()).contains("\"page\":0").contains("\"taille\":2");
    assertThat(secondePage.body()).contains("\"page\":1").contains("\"total\":6");
    assertThat(premierePage.body()).doesNotContain("Plomberie");
    assertThat(secondePage.body()).doesNotContain("Plomberie");
  }

  @Test
  void refuse_une_taille_de_page_superieure_au_maximum_serveur() throws Exception {
    HttpResponse<String> response = obtenir("/api/categories?taille=51");

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("La taille de page ne peut pas depasser 50 elements");
  }

  @Test
  void les_specialites_sont_consultables_et_filtrables_par_categorie() throws Exception {
    String idPlomberie = identifiantPlomberie();

    HttpResponse<String> toutes = obtenir("/api/specialites?taille=50");
    HttpResponse<String> plomberie =
        obtenir("/api/specialites?categorieId=" + idPlomberie + "&taille=50");

    assertThat(toutes.statusCode()).isEqualTo(200);
    assertThat(toutes.body()).contains("Fuite d'eau").contains("Tableau electrique");
    assertThat(plomberie.body()).contains("Fuite d'eau").doesNotContain("Tableau electrique");
  }

  private String identifiantPlomberie() throws Exception {
    Matcher trouveur = ID_CATEGORIE_PLOMBERIE.matcher(obtenir("/api/categories?taille=50").body());
    assertThat(trouveur.find()).isTrue();
    return trouveur.group(1);
  }

  private HttpResponse<String> obtenir(String chemin) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder().uri(URI.create("http://localhost:" + port + chemin)).GET().build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
