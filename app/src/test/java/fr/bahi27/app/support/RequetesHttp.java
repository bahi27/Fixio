package fr.bahi27.app.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Petit client HTTP des tests d'integration : envoie un corps JSON et un jeton optionnel. */
public final class RequetesHttp {

  private static final HttpClient CLIENT = HttpClient.newHttpClient();

  private final int port;

  public RequetesHttp(int port) {
    this.port = port;
  }

  public HttpResponse<String> envoyer(String methode, String chemin, String corps, String jeton)
      throws Exception {
    HttpRequest.Builder constructeur =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin));
    if (jeton != null) {
      constructeur.header("Authorization", "Bearer " + jeton);
    }
    if (corps == null) {
      constructeur.method(methode, HttpRequest.BodyPublishers.noBody());
    } else {
      constructeur.header("Content-Type", "application/json");
      constructeur.method(methode, HttpRequest.BodyPublishers.ofString(corps));
    }
    return CLIENT.send(constructeur.build(), HttpResponse.BodyHandlers.ofString());
  }
}
