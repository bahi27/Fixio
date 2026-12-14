package fr.bahi27.app.entreprise;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;

/** Client HTTP sans reseau : rend la reponse ou l'erreur preparee et garde les requetes recues. */
class ClientHttpSimule extends HttpClient {

  final List<HttpRequest> recues = new ArrayList<>();
  private final int statut;
  private final String corps;
  private final Exception erreur;

  private ClientHttpSimule(int statut, String corps, Exception erreur) {
    this.statut = statut;
    this.corps = corps;
    this.erreur = erreur;
  }

  static ClientHttpSimule repondant(int statut, String corps) {
    return new ClientHttpSimule(statut, corps, null);
  }

  static ClientHttpSimule echouant(Exception erreur) {
    return new ClientHttpSimule(0, null, erreur);
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> HttpResponse<T> send(HttpRequest requete, HttpResponse.BodyHandler<T> lecture)
      throws IOException, InterruptedException {
    recues.add(requete);
    if (erreur instanceof IOException entreeSortie) {
      throw entreeSortie;
    }
    if (erreur instanceof InterruptedException interruption) {
      throw interruption;
    }
    return (HttpResponse<T>) new Reponse(requete, statut, corps);
  }

  @Override
  public <T> CompletableFuture<HttpResponse<T>> sendAsync(
      HttpRequest requete, HttpResponse.BodyHandler<T> lecture) {
    throw new UnsupportedOperationException();
  }

  @Override
  public <T> CompletableFuture<HttpResponse<T>> sendAsync(
      HttpRequest requete,
      HttpResponse.BodyHandler<T> lecture,
      HttpResponse.PushPromiseHandler<T> promesses) {
    throw new UnsupportedOperationException();
  }

  @Override
  public Optional<CookieHandler> cookieHandler() {
    return Optional.empty();
  }

  @Override
  public Optional<Duration> connectTimeout() {
    return Optional.empty();
  }

  @Override
  public Redirect followRedirects() {
    return Redirect.NEVER;
  }

  @Override
  public Optional<ProxySelector> proxy() {
    return Optional.empty();
  }

  @Override
  public SSLContext sslContext() {
    return null;
  }

  @Override
  public SSLParameters sslParameters() {
    return null;
  }

  @Override
  public Optional<Authenticator> authenticator() {
    return Optional.empty();
  }

  @Override
  public Version version() {
    return Version.HTTP_1_1;
  }

  @Override
  public Optional<Executor> executor() {
    return Optional.empty();
  }

  private record Reponse(HttpRequest request, int statusCode, String body)
      implements HttpResponse<String> {

    @Override
    public Optional<HttpResponse<String>> previousResponse() {
      return Optional.empty();
    }

    @Override
    public HttpHeaders headers() {
      return HttpHeaders.of(Map.of(), (nom, valeur) -> true);
    }

    @Override
    public Optional<SSLSession> sslSession() {
      return Optional.empty();
    }

    @Override
    public URI uri() {
      return request.uri();
    }

    @Override
    public HttpClient.Version version() {
      return HttpClient.Version.HTTP_1_1;
    }
  }
}
