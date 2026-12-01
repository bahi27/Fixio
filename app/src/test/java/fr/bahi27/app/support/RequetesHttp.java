package fr.bahi27.app.support;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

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

  /** Envoie un fichier en multipart dans le champ "fichier", avec le nom et le type annonces. */
  public HttpResponse<String> envoyerFichier(
      String chemin, String nomFichier, String typeAnnonce, byte[] contenu, String jeton)
      throws Exception {
    String frontiere = "frontiere" + System.nanoTime();
    HttpRequest.Builder constructeur =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
            .header("Content-Type", "multipart/form-data; boundary=" + frontiere)
            .POST(
                HttpRequest.BodyPublishers.ofByteArray(
                    multipart(frontiere, nomFichier, typeAnnonce, contenu)));
    if (jeton != null) {
      constructeur.header("Authorization", "Bearer " + jeton);
    }
    return CLIENT.send(constructeur.build(), HttpResponse.BodyHandlers.ofString());
  }

  /** Telecharge un contenu binaire, pour comparer les octets et lire les en-tetes. */
  public HttpResponse<byte[]> telecharger(String chemin, String jeton) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
            .header("Authorization", "Bearer " + jeton)
            .GET()
            .build();
    return CLIENT.send(requete, HttpResponse.BodyHandlers.ofByteArray());
  }

  private static byte[] multipart(
      String frontiere, String nomFichier, String typeAnnonce, byte[] contenu) {
    ByteArrayOutputStream corps = new ByteArrayOutputStream();
    String entete =
        "--"
            + frontiere
            + "\r\nContent-Disposition: form-data; name=\"fichier\"; filename=\""
            + nomFichier
            + "\"\r\nContent-Type: "
            + typeAnnonce
            + "\r\n\r\n";
    corps.writeBytes(entete.getBytes(StandardCharsets.UTF_8));
    corps.writeBytes(contenu);
    corps.writeBytes(("\r\n--" + frontiere + "--\r\n").getBytes(StandardCharsets.UTF_8));
    return corps.toByteArray();
  }
}
