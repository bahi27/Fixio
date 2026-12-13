package fr.bahi27.app.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Se comporte comme le site dans un navigateur : cookie de session, en-tete Origin et jeton CSRF.
 * Chaque element peut etre change ou retire pour verifier qu'il est vraiment exige.
 */
public final class SiteWeb {

  public static final String ORIGINE = "https://fixio.test";

  private static final Pattern CSRF = Pattern.compile("\"jetonCsrf\":\"([^\"]+)\"");

  private final int port;
  private final String nomCookie;

  public SiteWeb(int port, String nomCookie) {
    this.port = port;
    this.nomCookie = nomCookie;
  }

  public HttpResponse<String> connecter(String email, String motDePasse, String origine)
      throws Exception {
    HttpRequest.Builder requete =
        Visiteurs.requete(port, "/api/auth/connexion")
            .header("Content-Type", "application/json")
            .header("X-Fixio-Client", "web")
            .POST(
                HttpRequest.BodyPublishers.ofString(
                    "{\"email\":\"%s\",\"motDePasse\":\"%s\"}".formatted(email, motDePasse)));
    if (origine != null) {
      requete.header("Origin", origine);
    }
    return HttpClient.newHttpClient().send(requete.build(), HttpResponse.BodyHandlers.ofString());
  }

  /** Valeur du cookie de session posee par une reponse. */
  public String cookie(HttpResponse<String> connexion) {
    String entete = connexion.headers().firstValue("Set-Cookie").orElseThrow();
    assertThat(entete).startsWith(nomCookie + "=");
    return entete.substring(nomCookie.length() + 1, entete.indexOf(';'));
  }

  public String jetonCsrf(String cookie) throws Exception {
    HttpResponse<String> reponse = envoyer("GET", "/api/csrf", null, cookie, null, null);
    assertThat(reponse.statusCode()).isEqualTo(200);
    Matcher trouve = CSRF.matcher(reponse.body());
    assertThat(trouve.find()).isTrue();
    return trouve.group(1);
  }

  public HttpResponse<String> envoyer(
      String methode, String chemin, String corps, String cookie, String csrf, String origine)
      throws Exception {
    HttpRequest.Builder requete =
        Visiteurs.requete(port, chemin)
            .header("Cookie", nomCookie + "=" + cookie)
            .header("Content-Type", "application/json")
            .method(methode, HttpRequest.BodyPublishers.ofString(corps == null ? "" : corps));
    if (csrf != null) {
      requete.header("X-CSRF-Token", csrf);
    }
    if (origine != null) {
      requete.header("Origin", origine);
    }
    return HttpClient.newHttpClient().send(requete.build(), HttpResponse.BodyHandlers.ofString());
  }
}
