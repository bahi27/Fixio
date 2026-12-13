package fr.bahi27.app.support;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Chaque requete des tests vient d'un visiteur different, annonce par le proxy comme en production.
 * Les limites par adresse IP restent donc celles du vrai lancement.
 */
public final class Visiteurs {

  private static final AtomicInteger SUIVANT = new AtomicInteger();

  private Visiteurs() {}

  public static HttpRequest.Builder requete(int port, String chemin) {
    return requeteDepuis(nouvelleAdresse(), port, chemin);
  }

  public static HttpRequest.Builder requeteDepuis(String adresseIp, int port, String chemin) {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
        .header("X-Forwarded-For", adresseIp);
  }

  /** Bloc reserve aux essais (198.18.0.0/15) : jamais une vraie adresse. */
  public static String nouvelleAdresse() {
    int numero = SUIVANT.getAndIncrement();
    return "198." + (18 + (numero >> 16 & 1)) + "." + (numero >> 8 & 255) + "." + (numero & 255);
  }
}
